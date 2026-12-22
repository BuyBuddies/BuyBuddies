package com.pwojtowicz.buybuddies.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pwojtowicz.buybuddies.data.entity.User
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE deletedAt IS NULL")
    fun getAll(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE firebaseUid = :firebaseUid")
    suspend fun getByFirebaseUid(firebaseUid: String): User?

    @Query("SELECT EXISTS(SELECT 1 FROM users WHERE firebaseUid IS NOT NULL AND firebaseUid != :firebaseUid)")
    suspend fun hasOtherAccounts(firebaseUid: String): Boolean

    @Query("DELETE FROM users WHERE firebaseUid IS NOT NULL AND firebaseUid != :firebaseUid")
    suspend fun deleteOtherAccounts(firebaseUid: String)

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getById(id: String): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(user: User)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(users: List<User>)

    @Update
    suspend fun update(user: User)

    @Delete
    suspend fun delete(user: User)

    @Query("DELETE FROM users")
    suspend fun deleteAll()

    @Query("DELETE FROM users WHERE firebaseUid = :firebaseUid")
    suspend fun deleteByFirebaseUid(firebaseUid: String)

    @Query("UPDATE users SET firebaseUid = :firebaseUid, syncStatus = :syncStatus WHERE id = :localId")
    suspend fun linkFirebaseUid(localId: String, firebaseUid: String, syncStatus: String = "PENDING")
}
