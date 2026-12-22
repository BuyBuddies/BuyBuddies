package com.pwojtowicz.buybuddies.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.enums.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface GroceryListDao {
    @Query("SELECT * FROM grocery_lists WHERE deletedAt IS NULL")
    fun getAll(): Flow<List<GroceryList>>

    @Query("""
        SELECT * FROM grocery_lists
        WHERE deletedAt IS NULL
          AND (ownerId = :userId OR id IN (
              SELECT groceryListId FROM grocery_list_members WHERE memberId = :userId
          ))
    """)
    fun getListsForUser(userId: String): Flow<List<GroceryList>>

    @Query("SELECT * FROM grocery_lists WHERE homeId = :homeId AND deletedAt IS NULL")
    fun getByHomeId(homeId: String): Flow<List<GroceryList>>

    @Query("SELECT * FROM grocery_lists WHERE ownerId = :ownerId AND deletedAt IS NULL")
    fun getByOwnerId(ownerId: String): Flow<List<GroceryList>>

    @Query("SELECT * FROM grocery_lists WHERE deletedAt IS NULL ORDER BY sortOrder ASC")
    fun getAllGroceryListsSorted(): Flow<List<GroceryList>>

    @Query("SELECT * FROM grocery_lists WHERE id = :id")
    suspend fun getById(id: String): GroceryList?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(groceryList: GroceryList)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groceryLists: List<GroceryList>)

    @Query("SELECT EXISTS(SELECT 1 FROM grocery_lists WHERE name = :name AND ownerId = :ownerId AND deletedAt IS NULL)")
    suspend fun exists(name: String, ownerId: String?): Boolean

    @Query("SELECT COUNT(*) FROM homes WHERE id = :homeId")
    suspend fun homeExists(homeId: String): Int

    @Query("SELECT COUNT(*) FROM users WHERE id = :userId")
    suspend fun userExists(userId: String): Int

    @Update
    suspend fun update(groceryList: GroceryList)

    @Update
    suspend fun updateGroceryLists(groceryLists: List<GroceryList>)

    @Delete
    suspend fun delete(groceryList: GroceryList)

    @Query("DELETE FROM grocery_lists WHERE ownerId = :ownerId")
    suspend fun deleteAllByOwnerId(ownerId: String)

    /** Keeps the lists of [ownerId] and of the local guest, whose user row has no Firebase account. */
    @Query("""
        DELETE FROM grocery_lists
        WHERE ownerId IS NOT NULL
          AND ownerId != :ownerId
          AND ownerId NOT IN (SELECT id FROM users WHERE firebaseUid IS NULL OR firebaseUid = :ownerId)
    """)
    suspend fun deleteListsOfOtherAccounts(ownerId: String)

    @Query("DELETE FROM grocery_lists")
    suspend fun deleteAll()

    @Query("SELECT * FROM grocery_lists WHERE ownerId = :ownerId ORDER BY updatedAt DESC")
    suspend fun getLatestByOwnerId(ownerId: String): List<GroceryList>

    @Query("DELETE FROM grocery_lists WHERE id = :groceryListId")
    suspend fun deleteById(groceryListId: String)

    @Upsert
    suspend fun upsertAll(groceryLists: List<GroceryList>)

    @Query("SELECT * FROM grocery_lists WHERE ownerId = :ownerId")
    suspend fun getAllByOwnerId(ownerId: String): List<GroceryList>

    /** Lists the server knows, including those deleted here but not there yet. */
    @Query("SELECT * FROM grocery_lists WHERE remoteId IS NOT NULL")
    suspend fun getAllWithRemoteId(): List<GroceryList>

    /** Deletions first, so that a new list can take the name of a deleted one. */
    @Query("""
        SELECT * FROM grocery_lists
        WHERE ownerId = :ownerId AND syncStatus != 'SYNCED'
        ORDER BY deletedAt IS NULL, createdAt
    """)
    suspend fun getUnsynced(ownerId: String): List<GroceryList>

    /** Does nothing if the list was changed again after [updatedAt]. */
    @Query("""
        UPDATE grocery_lists SET syncStatus = 'SYNCED', syncedAt = :syncedAt, deletedAt = NULL
        WHERE id = :id AND updatedAt = :updatedAt
    """)
    suspend fun markSynced(id: String, updatedAt: Long, syncedAt: Long = System.currentTimeMillis())

    /** The list still has to be sent if it was changed after [sentUpdatedAt]. */
    @Query("""
        UPDATE grocery_lists
        SET remoteId = :remoteId,
            syncStatus = CASE WHEN updatedAt = :sentUpdatedAt THEN 'SYNCED' ELSE 'PENDING' END,
            syncedAt = :syncedAt
        WHERE id = :id
    """)
    suspend fun setRemoteId(
        id: String,
        remoteId: String,
        sentUpdatedAt: Long,
        syncedAt: Long = System.currentTimeMillis()
    )

    /**
     * Applies a change made on this device and marks it as unsent. Returns the list as it was before, or null
     * if there is none. In one transaction, so that a sync can't set the server id in between and lose it.
     */
    @Transaction
    suspend fun changeLocally(id: String, change: (GroceryList) -> GroceryList): GroceryList? {
        val stored = getById(id) ?: return null
        update(
            change(stored).copy(
                updatedAt = maxOf(System.currentTimeMillis(), stored.updatedAt + 1),
                syncStatus = if (stored.remoteId == null) SyncStatus.LOCAL_ONLY else SyncStatus.PENDING
            )
        )
        return stored
    }

    @Query("UPDATE grocery_lists SET ownerId = :newOwnerId WHERE ownerId = :oldOwnerId")
    suspend fun changeOwner(oldOwnerId: String, newOwnerId: String)

    /**
     * Takes over the server's lists, matched by [GroceryList.remoteId]. Lists with unsent changes stay as they are.
     * Updates in place, because deleting and inserting a list again would delete its items too.
     */
    @Transaction
    suspend fun syncLists(ownerId: String, remoteLists: List<GroceryList>) {
        val stored = getAllWithRemoteId().associateBy { it.remoteId }
        val remoteIds = remoteLists.map { it.remoteId }.toSet()
        getAllByOwnerId(ownerId)
            .filter { it.isSynced() && it.remoteId !in remoteIds }
            .forEach { deleteById(it.id) }
        upsertAll(
            remoteLists.mapNotNull { remote ->
                val local = stored[remote.remoteId]
                when {
                    local == null -> remote
                    local.isSynced() -> remote.copy(id = local.id, homeId = local.homeId, sortOrder = local.sortOrder)
                    else -> null
                }
            }
        )
    }

    @Query("SELECT name FROM grocery_lists WHERE id = :groceryListId")
    fun observeName(groceryListId: String): Flow<String?>

    @Query("UPDATE grocery_lists SET name = :newName, updatedAt = :updatedAt WHERE id = :listId")
    suspend fun updateListName(listId: String, newName: String, updatedAt: Long = System.currentTimeMillis())
}