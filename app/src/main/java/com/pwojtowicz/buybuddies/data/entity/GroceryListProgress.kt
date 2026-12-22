package com.pwojtowicz.buybuddies.data.entity

/** How many items of a list are bought. Query result, not a table. */
data class GroceryListProgress(
    val listId: String,
    val purchasedCount: Int,
    val totalCount: Int
)
