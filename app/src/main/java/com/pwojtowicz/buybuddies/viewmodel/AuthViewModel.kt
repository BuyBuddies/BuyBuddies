package com.pwojtowicz.buybuddies.viewmodel

import android.content.Intent
import android.content.IntentSender
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pwojtowicz.buybuddies.auth.AuthorizationClient
import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.auth.SignInResult
import com.pwojtowicz.buybuddies.auth.SignInState
import com.pwojtowicz.buybuddies.auth.UserData
import com.pwojtowicz.buybuddies.data.api.AuthApiService
import com.pwojtowicz.buybuddies.data.db.LocalDataCleaner
import com.pwojtowicz.buybuddies.data.dto.UserDTO
import com.pwojtowicz.buybuddies.data.entity.User
import com.pwojtowicz.buybuddies.data.network.sync.DataSyncManager
import com.pwojtowicz.buybuddies.data.prefernces.PreferencesManager
import com.pwojtowicz.buybuddies.data.repository.GroceryListItemRepository
import com.pwojtowicz.buybuddies.data.repository.GroceryListRepository
import com.pwojtowicz.buybuddies.data.repository.UserRepository
import com.pwojtowicz.buybuddies.ui.message.AppMessage
import com.pwojtowicz.buybuddies.ui.message.MessageHandler
import com.pwojtowicz.buybuddies.utility.InstallManager
import com.pwojtowicz.buybuddies.utility.toIsoString
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authClient: AuthorizationClient,
    private val preferencesManager: PreferencesManager,
    private val installManager: InstallManager,
    private val guestModeManager: GuestModeManager,
    private val userRepository: UserRepository,
    private val groceryListRepository: GroceryListRepository,
    private val groceryListItemRepository: GroceryListItemRepository,
    private val messageHandler: MessageHandler,
    private val authApiService: AuthApiService,
    private val dataSyncManager: DataSyncManager,
    private val localDataCleaner: LocalDataCleaner
) : ViewModel() {
    private val _state = MutableStateFlow(SignInState())
    val state = _state.asStateFlow()

    private val _currentUser = MutableStateFlow<UserData?>(null)
    val currentUser = _currentUser.asStateFlow()

    init {
        _currentUser.value = authClient.getSignedInUser()
        // Read synchronously before first composition to avoid login screen flash
        _state.update { it.copy(isGuestMode = guestModeManager.isGuestMode()) }
        viewModelScope.launch {
            checkIfSignedIn()
            _state.update { it.copy(isLoading = false) }
        }
    }

    fun getCurrentUser(): UserData? {
        val user = authClient.getSignedInUser()
        _currentUser.value = user
        return user
    }

    fun isGuestMode(): Boolean {
        return state.value.isGuestMode
    }

    suspend fun signInWithIntent(intent: Intent): SignInResult {
        return authClient.signInWithIntent(intent)
    }

    suspend fun signIn(): IntentSender? {
        return authClient.signIn()
    }

    private fun checkIfSignedIn() {
        val currentUser = authClient.getSignedInUser()
        val isNewInstall = installManager.isNewInstall()

        Log.d(TAG, "Checking sign in - Signed in: ${currentUser != null}, IsNewInstall: $isNewInstall")

        if (isNewInstall && currentUser != null) {
            viewModelScope.launch {
                try {
                    _state.update { it.copy(
                        isSignedIn = false,
                        isSignInSuccessful = false
                    )}

                    endSession()

                    Log.d(TAG, "Successfully signed out user on new install")
                } catch (e: Exception) {
                    Log.e(TAG, "Error signing out user on new install", e)
                }
            }
        } else {
            _state.update { it.copy(
                isSignedIn = currentUser != null
            )}

            if (currentUser != null) {
                viewModelScope.launch {
                    try {
                        dataSyncManager.setupPeriodicSync()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error setting up sync", e)
                    }
                }
            }
        }
    }

    fun startSignIn(signInClick: () -> Unit) {
        Log.d("AuthViewModel", "Starting sign in process")
        viewModelScope.launch {
            setLoading(true)
            try {
                withTimeout(30_000) {
                    Log.d("AuthViewModel", "Executing sign in click")
                    signInClick()
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error during sign in", e)
                when (e) {
                    is TimeoutCancellationException -> handleError(e)
                    else -> handleError(e)
                }
            } finally {
                setLoading(false)
                Log.d("AuthViewModel", "Sign in process completed")
            }
        }
    }

    fun onSignInResult(result: SignInResult) {
        viewModelScope.launch {
            setLoading(true)
            try {
                processSignIn(result)
            } catch (e: Exception) {
                // Otherwise the Firebase session survives and the next launch counts as signed in
                authClient.signOut()
                handleError(e)
            } finally {
                setLoading(false)
            }
        }
    }

    private suspend fun processSignIn(result: SignInResult) {
        if (result.data == null) {
            throw Exception("Sign in failed: No user data")
        }

        try {
            // Before the guest migration: a rejected sign-in must leave the guest's lists alone
            val remoteUser = authenticateUser(result)
            localDataCleaner.clearOtherAccounts(result.data.firebaseUid)
            leaveGuestMode(result.data.firebaseUid)

            userRepository.saveUser(
                User(
                    firebaseUid = remoteUser.firebaseUid,
                    name = remoteUser.name,
                    email = remoteUser.email
                )
            )
            Log.d(TAG, "Successfully saved user to local database")

            dataSyncManager.setupPeriodicSync()
            dataSyncManager.requestImmediateSync()

            updateSuccessState(result.data)
        } catch (e: Exception) {
            Log.e(TAG, "Sign in error", e)
            throw e
        }
    }

    private suspend fun leaveGuestMode(firebaseUid: String) {
        if (!guestModeManager.isGuestMode()) return

        try {
            groceryListRepository.migrateGuestDataToAuthenticatedUser(firebaseUid)
        } catch (e: Exception) {
            Log.e(TAG, "Guest data migration failed, continuing sign-in", e)
        }
        guestModeManager.clearGuestMode()
    }

    /** Sync stops first, so it cannot write account data back after the wipe. */
    private suspend fun endSession() {
        dataSyncManager.cancelSync()
        authClient.signOut()
        if (!guestModeManager.isGuestMode()) {
            localDataCleaner.clearAll()
        }
    }

    private suspend fun authenticateUser(result: SignInResult): UserDTO {
        val userData = result.data!!
        val userDTO = createUserDTO(userData)

        return authApiService.createOrUpdateUser(userDTO)
    }


    private fun createUserDTO(userData: UserData) = UserDTO(
        id = null,
        firebaseUid = userData.firebaseUid,
        name = userData.username ?: "",
        email = userData.email ?: "",
        createdAt = System.currentTimeMillis().toIsoString(),
        updatedAt = System.currentTimeMillis().toIsoString()
    )

    private suspend fun updateUser(userDTO: UserDTO, authService: AuthApiService): UserDTO {
        Log.d(TAG, "Starting user update ")
        return try {
            val updatedUser = authService.updateUserData(userDTO)
            Log.d(TAG, "Update successful")
            updatedUser
        } catch (e: Exception) {
            when (e) {
                is HttpException -> {
                    Log.e(TAG, "HTTP Error message: ${e.message()}")
                }
                is IOException -> {
                    Log.e(TAG, "Network Error: ${e.message}")
                }
            }
            userDTO
        }
    }

    private suspend fun loadUserData() {
        try {
            groceryListRepository.fetchUserLists()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading user data", e)
        }
    }


    /**
     * Signing out deletes the account's data from this device, unsent changes included.
     * Tries to send them first, and returns false if some are left.
     */
    suspend fun sendUnsentChanges(): Boolean {
        if (guestModeManager.isGuestMode() || !hasUnsentChanges()) return true
        try {
            withTimeoutOrNull(SIGN_OUT_SYNC_TIMEOUT_MS) {
                groceryListRepository.fetchUserLists()
                groceryListItemRepository.syncAllItems()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't send unsent changes before sign-out", e)
        }
        return !hasUnsentChanges()
    }

    private suspend fun hasUnsentChanges() =
        groceryListRepository.hasUnsentLists() || groceryListItemRepository.hasUnsentItems()

    fun signOut() {
        viewModelScope.launch {
            try {
                if(state.value.isGuestMode) {
                    guestModeManager.clearGuestMode()
                    Log.d(TAG, "Guest user signed out")
                } else {
                    endSession()
                }
                resetState()
            } catch (e: Exception) {
                _state.update {
                    it.copy(signInError = e.message)
                }
                Log.e(TAG, "Error during sign out, ${state.value.signInError}", e)
            }
        }
    }

    private fun updateSuccessState(userData: UserData) {
        preferencesManager.isFirstInstall = false
        _state.update {
            it.copy(
                isSignInSuccessful = true,
                signInError = null,
                isSignedIn = true
            )
        }
    }

    private fun handleError(error: Exception) {
        Log.e(TAG, "Auth error: $error")
        _state.update {
            it.copy(
                isSignInSuccessful = false,
                signInError = error.message,
                isSignedIn = false
            )
        }

        viewModelScope.launch {
            messageHandler.showMessage(AppMessage.Error(error.message ?: "Error occurred"))
        }
    }

    private fun setLoading(isLoading: Boolean) {
        _state.update { it.copy(isLoading = isLoading) }
    }

    fun clearError() {
        _state.update { it.copy(signInError = null) }
    }

    fun setGuestMode(isGuest: Boolean) {
        viewModelScope.launch {
            guestModeManager.setGuestMode(isGuest = isGuest)
            _state.update { it.copy(isGuestMode = isGuest) }
            Log.d(TAG, "Guest mode set to: $isGuest")
        }
    }

    fun saveGuestModeToPreferences() {
        val isGuest = state.value.isGuestMode
        viewModelScope.launch {
            guestModeManager.setGuestMode(isGuest)
            Log.d(TAG, "Saved guest mode to preferences: $isGuest")
        }
    }

    fun resetState() {
        val currentUser = authClient.getSignedInUser()
        val isFirstInstall = preferencesManager.isFirstInstall
        val isGuestMode = guestModeManager.isGuestMode()

        _state.update {
            SignInState(
                isSignInSuccessful = false,
                isLoading = false,
                isSignedIn = currentUser != null && !isFirstInstall,
                signInError = null,
                isGuestMode = isGuestMode
            )
        }
    }

    fun resetLoadingState() {
        _state.update {
            it.copy(
                isLoading = false,
                signInError = null
            )
        }
    }

    companion object {
        private const val TAG = "AuthViewModel"
        private const val SIGN_OUT_SYNC_TIMEOUT_MS = 5_000L
    }
}
