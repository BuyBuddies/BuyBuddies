package com.pwojtowicz.buybuddies.data.db

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Removes account data from the device, so the next person to sign in cannot reach it
 */
@Singleton
class LocalDataCleaner @Inject constructor(
    private val database: BuyBuddiesDatabase
) {
    suspend fun clearAll() = withContext(Dispatchers.IO) {
        database.clearAllTables()
    }

    /**
     * Covers accounts that were signed out without [clearAll], such as by an older app version.
     * Guest lists stay, because they are migrated to the new account.
     */
    suspend fun clearOtherAccounts(firebaseUid: String) = database.withTransaction {
        if (database.userDao().hasOtherAccounts(firebaseUid)) {
            database.groceryListDao().deleteListsOfOtherAccounts(firebaseUid)
            database.userDao().deleteOtherAccounts(firebaseUid)
        }
    }
}
