package com.pwojtowicz.buybuddies.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pwojtowicz.buybuddies.data.network.NetworkConnectivityManager
import com.pwojtowicz.buybuddies.data.network.sync.DataSyncManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ConnectivityViewModel @Inject constructor(
    private val networkConnectivityManager: NetworkConnectivityManager,
    private val dataSyncManager: DataSyncManager
) : ViewModel() {

    val isConnected: StateFlow<Boolean> = networkConnectivityManager.isConnected

    init {
        // Others may have changed the lists while this device was offline
        viewModelScope.launch {
            isConnected.drop(1).filter { it }.collect { dataSyncManager.requestImmediateSync() }
        }
    }

    fun isCurrentlyConnected(): Boolean = networkConnectivityManager.isCurrentlyConnected()
}