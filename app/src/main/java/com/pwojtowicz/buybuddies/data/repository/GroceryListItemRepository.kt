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
import com.pwojtowicz.buybuddies.utility.toEpochMillis
import com.pwojtowicz.buybuddies.utility.toIsoString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class GroceryListItemRepository @Inject constructor(
    private val groceryListDao: GroceryListDao,
    private val groceryListItemDao: GroceryListItemDao,
    private val groceryListLabelDao: GroceryListLabelDao,
    private val guestModeManager: GuestModeManager,
    private val groceryListItemApiService: GroceryListItemApiService
) {
    companion object {
        private const val TAG = "GroceryListItemRepository"
    }

    /** Lets one request sequence run at a time, so that a refresh can't overtake an edit. */
    private val syncMutex = Mutex()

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
            syncMutex.withLock {
                var remoteItems = groceryListItemApiService.getItemsByList(listId)
                val unsynced = groceryListItemDao.getUnsynced(listId)
                if (unsynced.isNotEmpty()) {
                    unsynced.forEach { pushUnsynced(it, remoteItems) }
                    remoteItems = groceryListItemApiService.getItemsByList(listId)
                }
                groceryListItemDao.syncItems(listId, remoteItems.map { it.toEntity() })
                Log.i(TAG, "Synced ${remoteItems.size} items for list $listId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching grocery list items", e)
            throw handleApiError(e)
        }
    }

    /** Sends changes that were made offline, in every list that has some. */
    suspend fun syncUnsentItems() {
        if (guestModeManager.isGuestMode()) return
        groceryListItemDao.getListIdsWithUnsyncedItems().forEach { fetchGroceryItemsByListId(it) }
    }

    /** Skips an item that the server rejects, so that it can't block the others. */
    private suspend fun pushUnsynced(item: GroceryListItem, remoteItems: List<GroceryListItemDTO>) {
        try {
            when {
                item.isDeleted() -> pushDelete(item)
                item.isLocalOnly() -> {
                    // The server may have the item already, if only its answer got lost
                    val existing = remoteItems.find { it.groceryItemName == item.name }
                    val serverId = existing?.id ?: groceryListItemApiService.createListItem(item.toDto(id = "")).id
                    if (existing != null) {
                        groceryListItemApiService.createOrUpdateGroceryListItem(item.toDto(id = serverId))
                    }
                    groceryListItemDao.adoptServerId(item, serverId)
                }
                else -> pushUpdate(item)
            }
        } catch (e: HttpException) {
            Log.e(TAG, "Server rejected item ${item.id}", e)
        }
    }

    private suspend fun pushUpdate(item: GroceryListItem) {
        groceryListItemApiService.createOrUpdateGroceryListItem(item.toDto())
        groceryListItemDao.markSynced(item.id, item.updatedAt)
    }

    private suspend fun pushDelete(item: GroceryListItem) {
        val response = groceryListItemApiService.deleteGroceryItem(item.toDto())
        // 404 means that it is already gone
        if (!response.isSuccessful && response.code() != 404) throw HttpException(response)
        groceryListItemDao.delete(item)
    }

    suspend fun fetchGroceryListItems() {
        Log.i(TAG, "Fetching all user grocery items")

        if (guestModeManager.isGuestMode()) {
            Log.d(TAG, "Guest mode: using local items only")
            return
        }

        try {
            val remoteItems = groceryListItemApiService.getListItemByUser()
            Log.d(TAG, "Received ${remoteItems.size} items from remote")

            // Group by listId and sync each list separately (scoped delete)
            remoteItems.groupBy { it.groceryListId }.forEach { (listId, dtos) ->
                val entities = dtos.map { it.toEntity() }
                groceryListItemDao.syncItems(listId, entities)
            }
            Log.i(TAG, "Synced items across ${remoteItems.groupBy { it.groceryListId }.size} lists")
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching grocery list items", e)
            throw handleApiError(e)
        }
    }

    suspend fun createGroceryListItem(groceryListItem: GroceryListItem): String {
        Log.i(TAG, "Creating item in list ${groceryListItem.listId}")

        try {
            validateGroceryListItem(groceryListItem)?.let { throw it }

            if (guestModeManager.isGuestMode()) {
                Log.d(TAG, "Guest mode: Creating item locally only")
                groceryListItemDao.insert(groceryListItem)
                return groceryListItem.id
            }

            return syncMutex.withLock {
                val saved = try {
                    val created = groceryListItemApiService.createListItem(groceryListItem.toDto(id = ""))
                    groceryListItem.copy(
                        id = created.id,
                        syncStatus = SyncStatus.SYNCED,
                        syncedAt = System.currentTimeMillis()
                    )
                } catch (e: IOException) {
                    Log.w(TAG, "Server not reachable, the new item will be sent later", e)
                    groceryListItem.copy(syncStatus = SyncStatus.LOCAL_ONLY)
                }
                groceryListItemDao.insert(saved)
                saved.id
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating grocery list item", e)
            throw handleApiError(e)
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
            syncMutex.withLock { pushUpdate(updated) }
        } catch (e: IOException) {
            Log.w(TAG, "Server not reachable, item ${updated.id} will be sent later", e)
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
            syncMutex.withLock { pushDelete(deleted) }
        } catch (e: IOException) {
            Log.w(TAG, "Server not reachable, item ${deleted.id} will be deleted there later", e)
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

    private fun GroceryListItem.toDto(id: String = this.id) = GroceryListItemDTO(
        id = id,
        groceryListId = listId,
        groceryItemName = name,
        quantity = quantity,
        unit = unit.name,
        status = purchaseStatus,
        createdAt = createdAt.toIsoString(),
        updatedAt = updatedAt.toIsoString()
    )

    private fun GroceryListItemDTO.toEntity(): GroceryListItem = GroceryListItem(
        id = id.ifBlank { java.util.UUID.randomUUID().toString() },
        listId = groceryListId,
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
