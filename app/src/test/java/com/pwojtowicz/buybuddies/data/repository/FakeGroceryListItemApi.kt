package com.pwojtowicz.buybuddies.data.repository

import com.pwojtowicz.buybuddies.data.api.GroceryListItemApiService
import com.pwojtowicz.buybuddies.data.dto.GroceryListItemDTO
import com.pwojtowicz.buybuddies.data.enums.PurchaseStatus
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Keeps items in memory. Fails like a missing network when [isOnline] is false. */
class FakeGroceryListItemApi : GroceryListItemApiService {
    val items = linkedMapOf<String, GroceryListItemDTO>()
    var isOnline = true
    var errorCode: Int? = null
    var requestCount = 0
        private set
    private var nextId = 1

    /** Runs after an item was created here, but before the app gets the answer. */
    var beforeCreateAnswer: suspend () -> Unit = {}

    fun add(listId: String, name: String): String {
        val id = "server-${nextId++}"
        items[id] = GroceryListItemDTO(
            id = id,
            groceryListId = listId,
            groceryItemName = name,
            quantity = 1.0,
            unit = "PIECE",
            updatedAt = null,
            createdAt = null
        )
        return id
    }

    private fun answer() {
        requestCount++
        if (!isOnline) throw IOException("offline")
        errorCode?.let { throw HttpException(Response.error<Unit>(it, "".toResponseBody())) }
    }

    override suspend fun createListItem(listItemDTO: GroceryListItemDTO): GroceryListItemDTO {
        answer()
        val created = listItemDTO.copy(id = "server-${nextId++}")
        items[created.id] = created
        beforeCreateAnswer()
        return created
    }

    override suspend fun createOrUpdateGroceryListItem(listItemDTO: GroceryListItemDTO): GroceryListItemDTO {
        answer()
        items[listItemDTO.id] = listItemDTO
        return listItemDTO
    }

    override suspend fun getItemsByList(listId: String): List<GroceryListItemDTO> {
        answer()
        return items.values.filter { it.groceryListId == listId }
    }

    override suspend fun deleteGroceryItem(itemDTO: GroceryListItemDTO): Response<Unit> {
        answer()
        items.remove(itemDTO.id)
        return Response.success(Unit)
    }

    override suspend fun getListItem(id: String) = error("Not used")
    override suspend fun getListItemByUser() = error("Not used")
    override suspend fun getItemsByListAndStatus(listId: String, status: PurchaseStatus) = error("Not used")
    override suspend fun updateListItem(id: String, listItemDTO: GroceryListItemDTO) = error("Not used")
    override suspend fun updateItemStatus(id: String, status: PurchaseStatus) = error("Not used")
}
