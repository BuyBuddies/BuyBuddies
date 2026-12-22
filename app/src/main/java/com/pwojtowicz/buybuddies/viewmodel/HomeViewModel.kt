package com.pwojtowicz.buybuddies.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pwojtowicz.buybuddies.auth.AuthorizationClient
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListLabel
import com.pwojtowicz.buybuddies.data.entity.GroceryListProgress
import com.pwojtowicz.buybuddies.data.entity.GroceryListStatus
import com.pwojtowicz.buybuddies.data.repository.GroceryListItemRepository
import com.pwojtowicz.buybuddies.data.repository.GroceryListRepository
import com.pwojtowicz.buybuddies.data.repository.HomeRepository
import com.pwojtowicz.buybuddies.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authorizationClient: AuthorizationClient,
    private val groceryListItemRepository: GroceryListItemRepository,
    private val groceryListRepository: GroceryListRepository,
    private val userRepository: UserRepository,
    private val homeRepository: HomeRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    val currentUser = authorizationClient.getSignedInUser()
    val groceryLists = groceryListRepository.getListsForCurrentUser(
        currentUser?.firebaseUid ?: ""
    ).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000L),
        emptyList()
    )

    val groceryListLabels = groceryListItemRepository.getAllGroceryListLabels().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000L),
        emptyList()
    )

    val listProgress: StateFlow<Map<String, GroceryListProgress>> = groceryListItemRepository.getProgressByList()
        .map { progress -> progress.associateBy { it.listId } }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000L),
            emptyMap()
        )

    val filteredGroceryLists: StateFlow<List<GroceryList>> = combine(
        groceryLists,
        _uiState
    ) { lists, state ->
        lists.filter { groceryList ->
            (state.searchText.isEmpty() || groceryList.name.contains(state.searchText, ignoreCase = true)) &&
                    (state.selectedStatus == null || groceryList.listStatus == state.selectedStatus) &&
                    (state.selectedLabel == null || groceryListItemRepository.getLabelsForList(groceryList.id).first().contains(state.selectedLabel))
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000L),
        emptyList()
    )

    fun refreshGroceryLists() {
        viewModelScope.launch {
            try {
                groceryListRepository.fetchUserLists()
            } catch (e: Exception) {
                Log.e(TAG, "Error refreshing grocery lists", e)
            }
        }
    }

    private fun updateUiState(update: (HomeUiState) -> HomeUiState) {
        _uiState.value = update(_uiState.value)
    }

    fun setShowCardVisibility(newVisibility: Boolean) {
        updateUiState { it.copy(showCard = newVisibility) }
    }

    fun setShowMenuSheetVisibility(newVisibility: Boolean) {
        updateUiState { it.copy(showMenuSheet = newVisibility) }
    }

    fun setSearchText(query: String) {
        updateUiState { it.copy(searchText = query) }
    }

    fun setSelectedStatus(status: GroceryListStatus?) {
        updateUiState { it.copy(selectedStatus = status) }
    }

    fun setSelectedLabel(label: GroceryListLabel?) {
        updateUiState { it.copy(selectedLabel = label) }
    }

    fun setLongPressedGroceryList(groceryListId: String) {
        updateUiState { it.copy(longPressedListId = groceryListId) }
    }

    fun createGroceryList(name: String, description: String = "") {
        viewModelScope.launch {
            try {
                val ownerId = authorizationClient.getSignedInUser()?.firebaseUid ?: ""

                val newGroceryList = GroceryList(
                    name = name.trim(),
                    description = description.trim(),
                    ownerId = ownerId,
                    listStatus = GroceryListStatus.ACTIVE,
                )

                val newId = groceryListRepository.createGroceryList(newGroceryList)
                updateUiState { it.copy(
                    newListId = newId,
                    error = null
                )}
                sendNewList(newId)
            } catch (e: Exception) {
                Log.e(TAG, "Error creating list", e)
                val errorMessage = when (e) {
                    is IllegalStateException -> e.message ?: "Authentication error"
                    is IllegalArgumentException -> e.message ?: "Invalid input"
                    else -> "Failed to create list"
                }
                updateUiState { it.copy(error = errorMessage) }
            }
        }
    }

    /** The list is saved already, so a failure here is no reason to report that it wasn't created. */
    private suspend fun sendNewList(listId: String) {
        try {
            groceryListRepository.sendNewList(listId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Couldn't send new list $listId", e)
        }
    }

    fun updateListName(groceryListId: String, newName: String) {
        viewModelScope.launch {
            try {
                groceryListRepository.updateListName(groceryListId, newName)
            } catch (e: Exception) {
                Log.e(TAG, "Error updating list name", e)
                updateUiState { it.copy(error = "Failed to update list name") }
            }
        }
    }

    fun deleteGroceryListById(groceryListId: String) {
        viewModelScope.launch {
            try {
                setShowMenuSheetVisibility(false)
                groceryListRepository.deleteGroceryList(groceryListId)
            } catch (e: Exception) {
                Log.e(TAG, "Error deleting list", e)
                val errorMessage = when (e) {
                    is IllegalStateException -> e.message ?: "Authentication error"
                    is IllegalArgumentException -> e.message ?: "Invalid operation"
                    else -> "Failed to delete list"
                }
                updateUiState { it.copy(error = errorMessage) }
            }
        }
    }

    fun getLabelByListId(id: String) {
        viewModelScope.launch {
            try {
                val label = groceryListItemRepository.getLabelById(id)
                updateUiState { it.copy(selectedLabel = label) }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting label", e)
                updateUiState { it.copy(error = e.message) }
            }
        }
    }

    fun resetNewListId() {
        updateUiState { it.copy(newListId = null) }
    }

    fun clearError() {
        updateUiState { it.copy(error = null) }
    }

    companion object {
        private const val TAG = "HomeViewModel"
    }
}

data class HomeUiState(
    val showCard: Boolean = false,
    val showMenuSheet: Boolean = false,
    val newListId: String? = null,
    val longPressedListId: String = "",
    val searchText: String = "",
    val selectedStatus: GroceryListStatus? = null,
    val selectedLabel: GroceryListLabel? = null,
    val error: String? = null
)
