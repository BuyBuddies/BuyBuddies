package com.pwojtowicz.buybuddies.viewmodel

import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pwojtowicz.buybuddies.auth.AuthorizationClient
import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.enums.MeasurementUnit
import com.pwojtowicz.buybuddies.data.enums.PurchaseStatus
import com.pwojtowicz.buybuddies.data.repository.GroceryListItemRepository
import com.pwojtowicz.buybuddies.data.repository.GroceryListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class GroceryViewModel @Inject constructor(
   private val authorizationClient: AuthorizationClient,
   private val groceryListItemRepository: GroceryListItemRepository,
   private val groceryListRepository: GroceryListRepository,
   private val guestModeManager: GuestModeManager
): ViewModel() {
   private val _activeGroceryListId = MutableStateFlow<String?>(null)
   val activeGroceryListId: StateFlow<String?> = _activeGroceryListId

   private val _groceryListName = MutableStateFlow("")
   val groceryListName: StateFlow<String> = _groceryListName.asStateFlow()

   private val _groceryListItems = MutableStateFlow<List<GroceryListItem>>(emptyList())
   val groceryListItems: StateFlow<List<GroceryListItem>> = _groceryListItems.asStateFlow()

   private val _members = MutableStateFlow<List<String>>(emptyList())
   val members: StateFlow<List<String>> = _members.asStateFlow()

   private val _loading = MutableLiveData<Boolean>()
   val loading: LiveData<Boolean> = _loading

   private val _error = MutableLiveData<String?>()
   val error: LiveData<String?> = _error

   private val _messages = Channel<String>(Channel.BUFFERED)
   /** Outcome of an action the user just took, shown once. */
   val messages: Flow<String> = _messages.receiveAsFlow()

   private var itemsJob: Job? = null
   private var nameJob: Job? = null

   fun setActiveGroceryListId(listId: String?) {
      _activeGroceryListId.value = listId
      itemsJob?.cancel()
      if (listId != null) {
         itemsJob = viewModelScope.launch {
            groceryListItemRepository.getAllGroceryItemsByListId(listId)
               .collect { items -> _groceryListItems.value = items }
         }
         refreshGroceryListItems(listId)
      } else {
         _groceryListItems.value = emptyList()
      }
   }

   fun createGroceryItem(
      listId: String,
      name: String,
      quantity: Double = 0.0,
      unit: MeasurementUnit = MeasurementUnit.PIECE,
      status: PurchaseStatus = PurchaseStatus.PENDING
   ) {
      viewModelScope.launch {
         try {
            _loading.value = true

            val newGroceryListItem = GroceryListItem(
               listId = listId,
               name = name.trim(),
               quantity = quantity,
               unit = unit,
               purchaseStatus = status,
            )
            groceryListItemRepository.createGroceryListItem(newGroceryListItem)
         } catch (e: Exception) {
            Log.e(TAG, "Error creating grocery item", e)
            _messages.send(
               if (e is IllegalArgumentException) e.message ?: "Couldn't add ${name.trim()}"
               else "Couldn't add ${name.trim()}"
            )
            _error.value = when (e) {
               is IllegalStateException -> "Authentication error: ${e.message}"
               is IllegalArgumentException -> "Invalid input: ${e.message}"
               else -> "Failed to create item"
            }
         } finally {
            _loading.value = false
         }
      }
   }

   private fun refreshGroceryListItems(listId: String) {
      viewModelScope.launch {
         try {
            _loading.value = true
            groceryListItemRepository.fetchGroceryItemsByListId(listId)
         } catch (e: IOException) {
            // The stored items stay on screen, and the offline banner explains the rest
            Log.w(TAG, "Server not reachable, showing stored items", e)
         } catch (e: Exception) {
            Log.e(TAG, "Error fetching grocery items", e)
            _error.value = "Failed to load items"
            _messages.send("Couldn't refresh this list")
         } finally {
            _loading.value = false
         }
      }
   }

   fun updateListName(listId: String, newName: String) {
      viewModelScope.launch {
         try {
            _loading.value = true
            groceryListRepository.updateListName(listId, newName)
         } catch (e: Exception) {
            Log.e(TAG, "Error updating list name", e)
            _error.value = "Failed to update list name"
            _messages.send("Couldn't rename this list")
         } finally {
            _loading.value = false
         }
      }
   }

   fun deleteGroceryItem(groceryListItem: GroceryListItem) {
      viewModelScope.launch {
         try {
            _loading.value = true
            groceryListItemRepository.deleteGroceryItem(groceryListItem)
         } catch (e: Exception) {
            Log.e(TAG, "Error deleting grocery item", e)
            _messages.send("Couldn't delete ${groceryListItem.name}")
            _error.value = "Failed to delete item"
         } finally {
            _loading.value = false
         }
      }
   }

   fun toggleGroceryItemChecked(groceryItem: GroceryListItem) {
      val updatedStatus = if (groceryItem.purchaseStatus == PurchaseStatus.PENDING) {
         PurchaseStatus.PURCHASED
      } else {
         PurchaseStatus.PENDING
      }

      val updatedItem = groceryItem.copy(purchaseStatus = updatedStatus)
      Log.i(TAG, "Sending updated item: ${updatedItem.id}")

      viewModelScope.launch {
         try {
            groceryListItemRepository.updateItem(updatedItem)
         } catch (e: Exception) {
            Log.e(TAG, "Error updating grocery list item", e)
            _messages.send("Couldn't sync ${updatedItem.name}")
         }
      }
   }

   fun updateGroceryItem(groceryItem: GroceryListItem) {
      viewModelScope.launch {
         try {
            groceryListItemRepository.updateItem(groceryItem)
         } catch (e: SQLiteConstraintException) {
            Log.e(TAG, "Item name already used in this list", e)
            _messages.send("${groceryItem.name} is already on this list")
         } catch (e: Exception) {
            Log.e(TAG, "Error updating grocery list item", e)
            _messages.send("Couldn't sync ${groceryItem.name}")
         }
      }
   }

   fun deleteList(listId: String) {
      viewModelScope.launch {
         try {
            _loading.value = true
            groceryListRepository.deleteGroceryList(listId)
         } catch (e: Exception) {
            Log.e(TAG, "Error deleting list", e)
            _error.value = "Failed to delete list"
         } finally {
            _loading.value = false
         }
      }
   }

   fun addMember(email: String) {
      val listId = _activeGroceryListId.value
      val listName = _groceryListName.value

      if (listId != null && listName.isNotEmpty()) {
         viewModelScope.launch {
            try {
               _loading.value = true
               groceryListRepository.addMember(listId, listName, email)
               fetchMembers(listId)
            } catch (e: Exception) {
               Log.e(TAG, "Error adding member", e)
               _error.value = "Failed to add member"
               _messages.send(memberChangeFailure(e))
            } finally {
               _loading.value = false
            }
         }
      }
   }

   fun deleteMember(listId: String, email: String) {
      viewModelScope.launch {
         try {
            _loading.value = true
            groceryListRepository.removeMember(listId, email)
            fetchMembers(listId)
         } catch (e: Exception) {
            Log.e(TAG, "Error removing member", e)
            _error.value = "Failed to remove member"
            _messages.send(memberChangeFailure(e))
         } finally {
            _loading.value = false
         }
      }
   }

   fun fetchMembers(listId: String) {
      viewModelScope.launch {
         try {
            val membersList = groceryListRepository.getListMembers(listId)
            _members.value = membersList
         } catch (e: Exception) {
            Log.e(TAG, "Error fetching members", e)
            _error.value = "Failed to load members"
            _members.value = emptyList()
         }
      }
   }

   fun fetchGroceryListName(groceryListId: String) {
      nameJob?.cancel()
      nameJob = viewModelScope.launch {
         groceryListRepository.observeListName(groceryListId)
            .filterNotNull()
            .collect { name -> _groceryListName.value = name }
      }
   }

   private fun memberChangeFailure(e: Exception) =
      if (e is IOException) "You need a connection to change members" else "Couldn't change members"

   fun clearError() {
      _error.value = null
   }

   companion object {
      private const val TAG = "GroceryViewModel"
   }
}
