package com.pwojtowicz.buybuddies.data.repository

import com.pwojtowicz.buybuddies.data.api.GroceryListApiService
import com.pwojtowicz.buybuddies.data.dto.GroceryListDTO
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Keeps lists in memory. Fails like a missing network when [isOnline] is false. */
class FakeGroceryListApi : GroceryListApiService {
    val lists = linkedMapOf<String, GroceryListDTO>()
    var isOnline = true
    /** Status code for every request except [getMyLists]. */
    var errorCode: Int? = null
    /** Creates the list, but fails before the app gets the answer. */
    var loseCreateAnswer = false
    var requestCount = 0
        private set
    private var nextId = 1

    fun add(name: String, ownerId: String): String {
        val id = "${nextId++}"
        lists[id] = GroceryListDTO(
            id = id,
            name = name,
            ownerId = ownerId,
            homeId = null,
            status = "ACTIVE",
            updatedAt = null,
            createdAt = null
        )
        return id
    }

    private fun answer() {
        requestCount++
        if (!isOnline) throw IOException("offline")
    }

    private fun answerChange() {
        answer()
        errorCode?.let { throw HttpException(Response.error<Unit>(it, "".toResponseBody())) }
    }

    override suspend fun getMyLists(): List<GroceryListDTO> {
        answer()
        return lists.values.toList()
    }

    override suspend fun createGroceryList(groceryListDTO: GroceryListDTO): GroceryListDTO {
        answerChange()
        val id = add(groceryListDTO.name, groceryListDTO.ownerId!!)
        if (loseCreateAnswer) throw IOException("answer lost")
        return lists.getValue(id)
    }

    override suspend fun updateListName(listId: String, name: String): GroceryListDTO {
        answerChange()
        val renamed = lists[listId]?.copy(name = name)
            ?: throw HttpException(Response.error<Unit>(404, "".toResponseBody()))
        lists[listId] = renamed
        return renamed
    }

    override suspend fun deleteGroceryList(id: String): Response<Unit> {
        answer()
        errorCode?.let { return Response.error(it, "".toResponseBody()) }
        return if (lists.remove(id) != null) Response.success(Unit) else Response.error(404, "".toResponseBody())
    }

    override suspend fun getGroceryList(id: String) = error("Not used")
    override suspend fun updateGroceryList(id: String, groceryListDTO: GroceryListDTO) = error("Not used")
    override suspend fun addMember(listId: String, memberUserId: String) = error("Not used")
    override suspend fun removeMember(listId: String, memberUserId: String) = error("Not used")
    override suspend fun getListMembers(listId: String) = error("Not used")
    override suspend fun addMemberByEmail(listDto: GroceryListDTO, email: String) = error("Not used")
    override suspend fun removeMemberByEmail(listId: String, email: String) = error("Not used")
}
