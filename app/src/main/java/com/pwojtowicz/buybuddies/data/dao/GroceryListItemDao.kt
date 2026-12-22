package com.pwojtowicz.buybuddies.data.dao

import androidx.room.*
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.entity.GroceryListProgress
import com.pwojtowicz.buybuddies.data.enums.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface GroceryListItemDao {
    @Query("SELECT * FROM grocery_items WHERE deletedAt IS NULL")
    fun getAll(): Flow<List<GroceryListItem>>

    @Query("SELECT * FROM grocery_items WHERE listId = :listId AND deletedAt IS NULL")
    fun getByListId(listId: String): Flow<List<GroceryListItem>>

    @Query("""
        SELECT listId, SUM(purchaseStatus = 'PURCHASED') AS purchasedCount, COUNT(*) AS totalCount
        FROM grocery_items
        WHERE deletedAt IS NULL
        GROUP BY listId
    """)
    fun getProgressByList(): Flow<List<GroceryListProgress>>

    @Query("SELECT * FROM grocery_items WHERE id = :id")
    fun getById(id: String): Flow<GroceryListItem>

    @Query("SELECT EXISTS(SELECT 1 FROM grocery_items WHERE name = :name AND listId = :listId AND deletedAt IS NULL)")
    suspend fun exists(name: String, listId: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM grocery_items WHERE listId = :listId AND name = :name AND deletedAt IS NULL)")
    suspend fun existsByListIdAndName(listId: String, name: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(groceryListItem: GroceryListItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<GroceryListItem>)

    @Update
    suspend fun update(groceryListItem: GroceryListItem): Int

    @Delete
    suspend fun delete(groceryListItem: GroceryListItem)

    @Query("DELETE FROM grocery_items WHERE listId = :listId")
    suspend fun deleteByListId(listId: String)

    @Query("DELETE FROM grocery_items")
    suspend fun deleteAll()

    @Query("SELECT * FROM grocery_items WHERE id = :id")
    suspend fun findById(id: String): GroceryListItem?

    @Query("SELECT * FROM grocery_items WHERE listId = :listId AND syncStatus != 'SYNCED'")
    suspend fun getUnsynced(listId: String): List<GroceryListItem>

    @Query("SELECT EXISTS(SELECT 1 FROM grocery_items WHERE syncStatus != 'SYNCED')")
    suspend fun hasUnsyncedItems(): Boolean

    @Query("DELETE FROM grocery_items WHERE listId = :listId AND syncStatus = 'SYNCED'")
    suspend fun deleteSynced(listId: String)

    /** Does nothing if the item was edited again after [updatedAt]. */
    @Query("UPDATE grocery_items SET syncStatus = 'SYNCED', syncedAt = :syncedAt WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long, syncedAt: Long = System.currentTimeMillis())

    /**
     * Gives an item created on this device its server id, keeping edits made since [pushed] was sent.
     * Returns false if the item was deleted in the meantime.
     */
    @Transaction
    suspend fun adoptServerId(pushed: GroceryListItem, serverId: String): Boolean {
        val current = findById(pushed.id) ?: return false
        val isUnchanged = current.updatedAt == pushed.updatedAt
        delete(current)
        insert(
            current.copy(
                id = serverId,
                syncStatus = if (isUnchanged) SyncStatus.SYNCED else SyncStatus.PENDING,
                syncedAt = System.currentTimeMillis()
            )
        )
        return true
    }

    /** Replaces synced items with the server's. Items with unsent changes stay as they are. */
    @Transaction
    suspend fun syncItems(listId: String, items: List<GroceryListItem>) {
        deleteSynced(listId)
        val unsynced = getUnsynced(listId)
        val ids = unsynced.map { it.id }.toSet()
        val names = unsynced.map { it.name }.toSet()
        insertAll(items.filter { it.id !in ids && it.name !in names })
    }
}
