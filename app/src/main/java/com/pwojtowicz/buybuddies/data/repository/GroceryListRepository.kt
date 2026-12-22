package com.pwojtowicz.buybuddies.data.repository

import android.util.Log
import com.pwojtowicz.buybuddies.auth.AuthorizationClient
import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.data.api.GroceryListApiService
import com.pwojtowicz.buybuddies.data.dao.GroceryListDao
import com.pwojtowicz.buybuddies.data.dto.GroceryListDTO
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListStatus
import com.pwojtowicz.buybuddies.data.enums.SyncStatus
import com.pwojtowicz.buybuddies.data.network.isRefusal
import com.pwojtowicz.buybuddies.data.network.sync.DataSyncManager
import com.pwojtowicz.buybuddies.data.network.sync.SyncLock
import com.pwojtowicz.buybuddies.utility.toEpochMillis
import com.pwojtowicz.buybuddies.utility.toIsoString
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/**
 * Changes are saved on this device first and then sent. If the server can't be reached,
 * they are sent by [DataSyncManager] once there is a connection.
 */
class GroceryListRepository @Inject constructor(
    private val authClient: AuthorizationClient,
    private val groceryListApiService: GroceryListApiService,
    private val groceryListDao: GroceryListDao,
    private val guestModeManager: GuestModeManager,
    private val dataSyncManager: DataSyncManager,
    private val syncLock: SyncLock
) {
    companion object {
        private const val TAG = "GroceryListRepository"
    }

    /** Sends unsent changes, then loads the server's lists. Guests only have local lists. */
    suspend fun fetchUserLists() {
        Log.i(TAG, "Fetching user's grocery lists")

        if (guestModeManager.isGuestMode()) {
            Log.d(TAG, "Guest mode: using local lists only")
            return
        }

        try {
            val ownerId = authClient.getSignedInUser()?.firebaseUid ?: return
            syncLock.withLock {
                groceryListDao.getUnsynced(ownerId).forEach { pushUnsynced(it) }

                val remoteLists = groceryListApiService.getMyLists()
                groceryListDao.syncLists(ownerId, remoteLists.map { it.toEntity() })
                Log.i(TAG, "Synced ${remoteLists.size} lists to local DB")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching grocery lists", e)
            throw handleApiError(e)
        }
    }

    /** Skips a list that the server rejects, so that it can't block the others. */
    private suspend fun pushUnsynced(list: GroceryList) {
        try {
            push(list)
        } catch (e: HttpException) {
            Log.e(TAG, "Server rejected list ${list.id}", e)
            // The server's version replaces a refused rename or delete with the next refresh
            if (e.isRefusal() && list.remoteId != null) groceryListDao.markSynced(list.id, list.updatedAt)
        }
    }

    private suspend fun push(list: GroceryList) {
        when {
            list.isDeleted() -> pushDelete(list)
            list.remoteId == null -> pushCreate(list)
            else -> {
                groceryListApiService.updateListName(list.remoteId, list.name)
                groceryListDao.markSynced(list.id, list.updatedAt)
            }
        }
    }

    private suspend fun pushCreate(list: GroceryList) {
        // The server may have the list already, if only its answer got lost
        val knownIds = groceryListDao.getAllWithRemoteId().map { it.remoteId }.toSet()
        val existing = groceryListApiService.getMyLists().find {
            it.id !in knownIds && it.ownerId == list.ownerId && it.name.trimQuotes() == list.name
        }
        // Stopping between the two steps would create the list twice
        withContext(NonCancellable) {
            val remoteId = existing?.id ?: groceryListApiService.createGroceryList(list.toDto(id = "")).id
            groceryListDao.setRemoteId(list.id, remoteId, list.updatedAt)
        }
    }

    private suspend fun pushDelete(list: GroceryList) {
        if (list.remoteId != null) {
            val response = groceryListApiService.deleteGroceryList(list.remoteId)
            // 404 means that it is already gone
            if (!response.isSuccessful && response.code() != 404) throw HttpException(response)
        }
        groceryListDao.deleteById(list.id)
    }

    /** Sends a change that was just saved. A change that can't be sent now stays unsent until the next sync. */
    private suspend fun sendNow(listId: String) {
        try {
            syncLock.withLock {
                groceryListDao.getById(listId)?.takeUnless { it.isSynced() }?.let { push(it) }
            }
        } catch (e: IOException) {
            Log.w(TAG, "Server not reachable, list $listId will be sent later", e)
            dataSyncManager.requestImmediateSync()
        } catch (e: HttpException) {
            if (e.isRefusal()) throw e
            Log.w(TAG, "Server can't take list $listId now, it will be sent later", e)
            dataSyncManager.requestImmediateSync()
        }
    }

    /** Only saves the list, so that it can be opened at once. Follow up with [sendNewList]. */
    suspend fun createGroceryList(groceryList: GroceryList): String {
        Log.i(TAG, "Creating new grocery list")

        val ownerId = if (guestModeManager.isGuestMode()) guestModeManager.getGuestUserId() else groceryList.ownerId
        val list = groceryList.copy(ownerId = ownerId, syncStatus = SyncStatus.LOCAL_ONLY)
        validateGroceryList(list)?.let { throw it }
        groceryListDao.insert(list)
        return list.id
    }

    suspend fun sendNewList(listId: String) {
        if (guestModeManager.isGuestMode()) return
        try {
            sendNow(listId)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending new list", e)
            throw handleApiError(e)
        }
    }

    suspend fun hasUnsentLists(): Boolean {
        val ownerId = authClient.getSignedInUser()?.firebaseUid ?: return false
        return groceryListDao.getUnsynced(ownerId).isNotEmpty()
    }

    suspend fun addMember(listId: String, listName: String, email: String) {
        Log.i(TAG, "Adding member to list $listId")
        if (guestModeManager.isGuestMode()) throw IllegalStateException("Member management not available in guest mode")

        try {
            val currentList = groceryListDao.getById(listId)
                ?: throw IllegalStateException("List not found")
            groceryListApiService.addMemberByEmail(currentList.toDto(id = remoteIdOf(listId)), email)
            Log.d(TAG, "Successfully added member on remote")
        } catch (e: Exception) {
            Log.e(TAG, "Error adding member to list", e)
            throw handleApiError(e)
        }
    }

    suspend fun updateListName(listId: String, newName: String) {
        Log.i(TAG, "Updating list name for $listId")
        if (newName.isBlank()) throw IllegalArgumentException("List name cannot be empty")

        val stored = groceryListDao.changeLocally(listId) { it.copy(name = newName) }
            ?: throw IllegalStateException("List not found")
        sendChange(stored)
    }

    suspend fun deleteGroceryList(listId: String) {
        Log.i(TAG, "Deleting grocery list: $listId")
        if (guestModeManager.isGuestMode()) {
            groceryListDao.deleteById(listId)
            return
        }
        // Hidden right away, and removed once the server has deleted it
        val stored = groceryListDao.changeLocally(listId) { it.copy(deletedAt = System.currentTimeMillis()) } ?: return
        sendChange(stored)
    }

    /** Goes back to [stored], the list before the change, if the server refuses it. */
    private suspend fun sendChange(stored: GroceryList) {
        if (guestModeManager.isGuestMode()) return

        try {
            sendNow(stored.id)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending change of list ${stored.id}", e)
            if (e is HttpException && stored.remoteId != null) groceryListDao.update(stored)
            throw handleApiError(e)
        }
    }

    suspend fun getListMembers(listId: String): List<String> {
        Log.i(TAG, "Fetching members for list $listId")
        if (guestModeManager.isGuestMode()) {
            return listOf(guestModeManager.getCurrentGuestUserId() ?: "")
        }
        return try {
            groceryListApiService.getListMembers(remoteIdOf(listId))
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching list members", e)
            throw handleApiError(e)
        }
    }

    suspend fun removeMember(listId: String, email: String) {
        Log.i(TAG, "Removing member from list $listId")
        if (guestModeManager.isGuestMode()) throw IllegalStateException("Member management not available in guest mode")

        try {
            groceryListApiService.removeMemberByEmail(remoteIdOf(listId), email)
            Log.d(TAG, "Successfully removed member on remote")
        } catch (e: Exception) {
            Log.e(TAG, "Error removing member from list", e)
            throw handleApiError(e)
        }
    }

    /** Null if the list was deleted. */
    fun observeListName(groceryListId: String): Flow<String?> = groceryListDao.observeName(groceryListId)

    suspend fun changeStatus(groceryListId: String, status: GroceryListStatus) {
        groceryListDao.getById(groceryListId)?.let {
            groceryListDao.update(it.copy(listStatus = status, updatedAt = System.currentTimeMillis()))
        }
    }

    fun getListsForCurrentUser(userId: String): Flow<List<GroceryList>> {
        val effectiveUserId = if (guestModeManager.isGuestMode()) {
            guestModeManager.getCurrentGuestUserId() ?: userId
        } else {
            userId
        }
        Log.d(TAG, "Getting grocery lists for current user")
        return groceryListDao.getListsForUser(effectiveUserId)
    }

    /** Hands the guest's lists over to the account. The next sync creates them on the server. */
    suspend fun migrateGuestDataToAuthenticatedUser(authenticatedUserId: String) {
        val guestUserId = guestModeManager.getCurrentGuestUserId() ?: return
        Log.i(TAG, "Migrating guest lists to signed-in user")
        groceryListDao.changeOwner(guestUserId, authenticatedUserId)
    }

    /** Members only exist on the server, so a list that isn't there yet can't have any. */
    private suspend fun remoteIdOf(listId: String): String =
        groceryListDao.getById(listId)?.remoteId ?: throw IOException("List $listId is not on the server yet")

    private suspend fun validateGroceryList(groceryList: GroceryList): Throwable? = when {
        groceryList.name.isBlank() -> IllegalArgumentException("List name cannot be empty")
        groceryListDao.exists(groceryList.name, groceryList.ownerId) ->
            IllegalArgumentException("A list with this name already exists")
        else -> null
    }

    private fun GroceryListDTO.toEntity() = GroceryList(
        id = id,
        remoteId = id,
        name = name.trimQuotes(),
        description = description,
        ownerId = ownerId,
        listStatus = GroceryListStatus.entries.firstOrNull { it.name == status } ?: GroceryListStatus.ACTIVE,
        updatedAt = updatedAt.toEpochMillis(),
        createdAt = createdAt.toEpochMillis(),
        syncStatus = SyncStatus.SYNCED,
        syncedAt = System.currentTimeMillis()
    )

    private fun GroceryList.toDto(id: String): GroceryListDTO = GroceryListDTO(
        id = id,
        name = name,
        description = description,
        ownerId = ownerId,
        homeId = homeId,
        status = listStatus.name,
        createdAt = createdAt.toIsoString(),
        updatedAt = updatedAt.toIsoString()
    )

    private fun String.trimQuotes() =
        if (startsWith("\"") && endsWith("\"")) substring(1, length - 1) else this

    private fun handleApiError(e: Exception): Throwable {
        if (guestModeManager.isGuestMode()) {
            return if (e is HttpException) {
                IllegalStateException("This operation requires an internet connection in guest mode")
            } else e
        }
        return when (e) {
            is HttpException -> when (e.code()) {
                401 -> IllegalStateException("Authentication failed - please sign in again")
                403 -> IllegalStateException("Not authorized for this operation")
                404 -> IllegalStateException("List not found")
                else -> IllegalStateException("Server error: ${e.message}")
            }
            else -> e
        }
    }
}
