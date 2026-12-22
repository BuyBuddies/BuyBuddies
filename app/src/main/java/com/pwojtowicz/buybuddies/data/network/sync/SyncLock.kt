package com.pwojtowicz.buybuddies.data.network.sync

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lets one request sequence run at a time, so that a refresh can't overtake an edit.
 * Lists and items share it, because an item can only be sent after its list.
 */
@Singleton
class SyncLock @Inject constructor() {
    private val mutex = Mutex()

    suspend fun <T> withLock(block: suspend () -> T): T = mutex.withLock { block() }
}
