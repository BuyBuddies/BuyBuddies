package com.pwojtowicz.buybuddies.data.repository

import android.util.Log
import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.data.api.GroceryListItemApiService
import com.pwojtowicz.buybuddies.data.dao.GroceryListDao
import com.pwojtowicz.buybuddies.data.dao.GroceryListItemDao
import com.pwojtowicz.buybuddies.data.dao.GroceryListLabelDao
import com.pwojtowicz.buybuddies.data.dto.GroceryListItemDTO
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.entity.GroceryListLabel
import com.pwojtowicz.buybuddies.data.entity.GroceryListProgress
import com.pwojtowicz.buybuddies.data.enums.MeasurementUnit
import com.pwojtowicz.buybuddies.data.enums.SyncStatus
import com.pwojtowicz.buybuddies.data.network.isRefusal
import com.pwojtowicz.buybuddies.data.network.sync.DataSyncManager
import com.pwojtowicz.buybuddies.data.network.sync.SyncLock
import com.pwojtowicz.buybuddies.utility.toEpochMillis
import com.pwojtowicz.buybuddies.utility.toIsoString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class GroceryListItemRepository @Inject constructor(
    private val groceryListDao: GroceryListDao,
    private val groceryListItemDao: GroceryListItemDao,
    private val groceryListLabelDao: GroceryListLabelDao,
    private val guestModeManager: GuestModeManager,
    private val groceryListItemApiService: GroceryListItemApiService,
    private val dataSyncManager: DataSyncManager,
    private val syncLock: SyncLock
) {
    companion object {
        private const val TAG = "GroceryListItemRepository"
    }

    // ### Grocery List Operations ###

    fun getAllGroceryLists(): Flow<List<GroceryList>> = groceryListDao.getAllGroceryListsSorted()

    suspend fun insertGroceryList(groceryList: GroceryList) {
        try {
            groceryListDao.insert(groceryList)
        } catch (e: Exception) {
            Log.e(TAG, "Error inserting GroceryList", e)
            throw e
        }
    }

    suspend fun deleteGroceryList(groceryList: GroceryList) {
        groceryListDao.delete(groceryList)
    }

    /** Sends unsent changes of the list, then loads the server's items. Guests only have local items. */
    suspend fun fetchGroceryItemsByListId(listId: String) {
        if (guestModeManager.isGuestMode()) {
            Log.d(TAG, "Guest mode: using local items only")
            return
        }

        Log.i(TAG, "Fetching items for list $listId")
        try {
            syncLock.withLock {
                val remoteListId = remoteListIdOf(listId)
                if (remoteListId == null) {
                    Log.d(TAG, "List $listId is not on the server yet")
                    return@withLock
                }
                var remoteItems = groceryListItemApiService.getItemsByList(remoteListId)
                val unsynced = groceryListItemDao.getUnsynced(listId)
                if (unsynced.isNotEmpty()) {
                    unsynced.forEach { pushUnsynced(it, remoteListId, remoteItems) }
                    remoteItems = groceryListItemApiService.getItemsByList(remoteListId)
                }
                groceryListItemDao.syncItems(listId, remoteItems.map { it.toEntity(listId) })
                Log.i(TAG, "Synced ${remoteItems.size} items for list $listId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching grocery list items", e)
            throw handleApiError(e)
        }
    }

    /**
     * Sends unsent changes and loads the items of every list, so that lists can be opened offline
     * even if they never were before. Call it after the lists themselves were synced.
     */
    suspend fun syncAllItems() {
        if (guestModeManager.isGuestMode()) return
        groceryListDao.getAllWithRemoteId().filterNot { it.isDeleted() }.forEach { list ->
            try {
                fetchGroceryItemsByListId(list.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                Log.e(TAG, "Skipping list ${list.id}, the server rejected it", e)
            }
        }
    }

    suspend fun hasUnsentItems(): Boolean =
        !guestModeManager.isGuestMode() && groceryListItemDao.hasUnsyncedItems()

    /** Null while the list only exists on this device. */
    private suspend fun remoteListIdOf(listId: String): String? =
        groceryListDao.getById(listId)?.takeUnless { it.isDeleted() }?.remoteId

    /** Skips an item that the server rejects, so that it can't block the others. */
    private suspend fun pushUnsynced(
        item: GroceryListItem,
        remoteListId: String,
        remoteItems: List<GroceryListItemDTO>
    ) {
        try {
            when {
                item.isDeleted() -> pushDelete(item, remoteListId)
                item.isLocalOnly() -> pushCreate(item, remoteListId, remoteItems)
                else -> pushUpdate(item, remoteListId)
            }
        } catch (e: HttpException) {
            Log.e(TAG, "Server rejected item ${item.id}", e)
        }
    }

    private suspend fun pushCreate(
        item: GroceryListItem,
        remoteListId: String,
        remoteItems: List<GroceryListItemDTO>
    ) {
        // The server may have the item already, if only its answer got lost
        val existing = remoteItems.find { it.groceryItemName == item.name }
        // Stopping between sending and saving the id would create the item twice
        val serverId = withContext(NonCancellable) {
            val serverId = if (existing != null) {
                groceryListItemApiService.createOrUpdateGroceryListItem(item.toDto(remoteListId, id = existing.id))
                existing.id
            } else {
                groceryListItemApiService.createListItem(item.toDto(remoteListId, id = "")).id
            }
            val isKept = groceryListItemDao.adoptServerId(item, serverId)
            if (!isKept && existing == null) pushDelete(item.copy(id = serverId), remoteListId)
            serverId
        }
        // The user may have edited the item while it was being created
        groceryListItemDao.findById(serverId)?.takeIf { it.needsSync() }?.let { pushUpdate(it, remoteListId) }
    }

    private suspend fun pushUpdate(item: GroceryListItem, remoteListId: String) {
        groceryListItemApiService.createOrUpdateGroceryListItem(item.toDto(remoteListId))
        groceryListItemDao.markSynced(item.id, item.updatedAt)
    }

    private suspend fun pushDelete(item: GroceryListItem, remoteListId: String) {
        val response = groceryListItemApiService.deleteGroceryItem(item.toDto(remoteListId))
        // 404 means that it is already gone
        if (!response.isSuccessful && response.code() != 404) throw HttpException(response)
        groceryListItemDao.delete(item)
    }

    /** Saves the item on this device first. If the server can't take it now, it is sent on the next sync. */
    suspend fun createGroceryListItem(groceryListItem: GroceryListItem): String {
        Log.i(TAG, "Creating item in list ${groceryListItem.listId}")

        try {
            validateGroceryListItem(groceryListItem)?.let { throw it }

            groceryListItemDao.insert(groceryListItem.copy(syncStatus = SyncStatus.LOCAL_ONLY))
            if (!guestModeManager.isGuestMode()) sendNewItem(groceryListItem.id)
            return groceryListItem.id
        } catch (e: Exception) {
            Log.e(TAG, "Error creating grocery list item", e)
            throw handleApiError(e)
        }
    }

    private suspend fun sendNewItem(itemId: String) {
        try {
            syncLock.withLock {
                // Read again: a sync may have sent it while this waited, and then it has another id
                val item = groceryListItemDao.findById(itemId) ?: return@withLock
                // The sync that creates the list sends its items too
                val remoteListId = remoteListIdOf(item.listId) ?: return@withLock
                pushCreate(item, remoteListId, groceryListItemApiService.getItemsByList(remoteListId))
            }
        } catch (e: IOException) {
            Log.w(TAG, "Server not reachable, the new item will be sent later", e)
            dataSyncManager.requestImmediateSync()
        } catch (e: HttpException) {
            if (e.isRefusal()) {
                groceryListItemDao.findById(itemId)?.let { groceryListItemDao.delete(it) }
                throw e
            }
            Log.w(TAG, "Server can't take the new item now, it will be sent later", e)
            dataSyncManager.requestImmediateSync()
        }
    }

    /** Saves the item on this device first. If the server can't be reached, it is sent on the next sync. */
    suspend fun updateItem(groceryListItem: GroceryListItem) {
        // Take the status from the database: the caller's copy may be older than the last sync
        val stored = groceryListItemDao.findById(groceryListItem.id)
            ?: throw IllegalStateException("Item not found")
        val updated = groceryListItem.copy(
            updatedAt = maxOf(System.currentTimeMillis(), stored.updatedAt + 1),
            syncStatus = if (stored.isLocalOnly()) SyncStatus.LOCAL_ONLY else SyncStatus.PENDING
        )
        groceryListItemDao.update(updated)
        // An item that the server doesn't know yet is created there by the next sync
        if (guestModeManager.isGuestMode() || updated.isLocalOnly()) return

        try {
            syncLock.withLock {
                remoteListIdOf(updated.listId)?.let { pushUpdate(updated, it) }
            }
        } catch (e: IOException) {
            Log.w(TAG, "Server not reachable, item ${updated.id} will be sent later", e)
            dataSyncManager.requestImmediateSync()
        } catch (e: Exception) {
            Log.e(TAG, "Error updating remote item", e)
            throw handleApiError(e)
        }
    }

    // ### Grocery Item Operations ###

    fun getAllGroceryItemsByListId(listId: String): Flow<List<GroceryListItem>> =
        groceryListItemDao.getByListId(listId)

    fun getProgressByList(): Flow<List<GroceryListProgress>> = groceryListItemDao.getProgressByList()

    suspend fun insertGroceryItem(groceryListItem: GroceryListItem) =
        groceryListItemDao.insert(groceryListItem)

    suspend fun deleteGroceryItem(groceryListItem: GroceryListItem) {
        Log.i(TAG, "Deleting item ${groceryListItem.id} from list ${groceryListItem.listId}")
        val stored = groceryListItemDao.findById(groceryListItem.id) ?: return
        if (guestModeManager.isGuestMode() || stored.isLocalOnly()) {
            groceryListItemDao.delete(stored)
            return
        }

        // Hidden right away, and removed once the server has deleted it
        val now = System.currentTimeMillis()
        val deleted = stored.copy(deletedAt = now, updatedAt = now, syncStatus = SyncStatus.PENDING)
        groceryListItemDao.update(deleted)
        try {
            syncLock.withLock {
                remoteListIdOf(deleted.listId)?.let { pushDelete(deleted, it) }
            }
        } catch (e: IOException) {
            Log.w(TAG, "Server not reachable, item ${deleted.id} will be deleted there later", e)
            dataSyncManager.requestImmediateSync()
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting grocery item", e)
            groceryListItemDao.update(stored)
            throw handleApiError(e)
        }
    }

    suspend fun deleteAllGroceryItems() = groceryListItemDao.deleteAll()

    // ### GroceryListLabel Operations ###

    fun getAllGroceryListLabels(): Flow<List<GroceryListLabel>> = groceryListLabelDao.getAll()

    suspend fun getLabelById(id: String): GroceryListLabel? = groceryListLabelDao.getById(id)

    fun getLabelsForList(listId: String): Flow<List<GroceryListLabel>> =
        groceryListLabelDao.getLabelsForList(listId)

    private suspend fun validateGroceryListItem(item: GroceryListItem): Throwable? = when {
        item.name.isBlank() -> IllegalArgumentException("Item name cannot be empty")
        groceryListItemDao.exists(item.name, item.listId) ->
            IllegalArgumentException("An item with this name already exists in the list")
        else -> null
    }

    private fun GroceryListItem.toDto(remoteListId: String, id: String = this.id) = GroceryListItemDTO(
        id = id,
        groceryListId = remoteListId,
        groceryItemName = name,
        quantity = quantity,
        unit = unit.name,
        status = purchaseStatus,
        createdAt = createdAt.toIsoString(),
        updatedAt = updatedAt.toIsoString()
    )

    private fun GroceryListItemDTO.toEntity(listId: String): GroceryListItem = GroceryListItem(
        id = id.ifBlank { java.util.UUID.randomUUID().toString() },
        listId = listId,
        name = groceryItemName,
        quantity = quantity,
        unit = MeasurementUnit.entries.firstOrNull { it.name == unit } ?: MeasurementUnit.PIECE,
        categoryId = null,
        purchaseStatus = status,
        updatedAt = updatedAt.toEpochMillis(),
        createdAt = createdAt.toEpochMillis(),
        syncStatus = SyncStatus.SYNCED,
        syncedAt = System.currentTimeMillis()
    )

    private fun handleApiError(e: Exception): Throwable = when (e) {
        is HttpException -> when (e.code()) {
            401 -> IllegalStateException("Authentication failed - please log in again")
            403 -> IllegalStateException("Not authorized for this operation")
            404 -> IllegalStateException("Item not found")
            else -> IllegalStateException("Server error: ${e.message}")
        }
        else -> e
    }
}
