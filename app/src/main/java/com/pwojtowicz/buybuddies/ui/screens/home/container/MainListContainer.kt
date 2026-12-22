package com.pwojtowicz.buybuddies.ui.screens.home.container

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListLabel
import com.pwojtowicz.buybuddies.data.entity.GroceryListProgress
import com.pwojtowicz.buybuddies.data.entity.GroceryListStatus
import com.pwojtowicz.buybuddies.ui.components.ContainerCard
import com.pwojtowicz.buybuddies.ui.components.EmptyState
import com.pwojtowicz.buybuddies.ui.theme.Motion

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainListContainer(
    modifier: Modifier,
    hasActiveFilter: Boolean,
    groceryLists: List<GroceryList>,
    listProgress: Map<String, GroceryListProgress>,
    groceryListLabels: List<GroceryListLabel>,
    onClickGroceryList: (String) -> Unit,
    onOpenListMenu: (String) -> Unit,
    onSearchInput: (String) -> Unit,
    onStatusFilterChange: (GroceryListStatus?) -> Unit,
    onLabelFilterChange: (GroceryListLabel?) -> Unit
) {
    ContainerCard(
        modifier = modifier,
        contentPadding = 0.dp
    ) {
        Column {
            MainFilterContainer(
                onSearchInput = onSearchInput,
                onStatusFilterChange = onStatusFilterChange,
                onLabelFilterChange = onLabelFilterChange,
                groceryListLabels = groceryListLabels
            )

            LazyVerticalGrid(
                modifier = Modifier.fillMaxSize(),
                columns = GridCells.Adaptive(minSize = 280.dp),
                // Bottom space keeps the last card clear of the add button
                contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (groceryLists.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (hasActiveFilter) {
                            EmptyState(
                                icon = Icons.Default.Search,
                                title = "No matching lists",
                                message = "Try another name or filter."
                            )
                        } else {
                            EmptyState(
                                icon = Icons.Default.ShoppingCart,
                                title = "No lists yet",
                                message = "Tap New list to create your first one."
                            )
                        }
                    }
                }

                items(groceryLists, key = { it.id }) { groceryList ->
                    GroceryListCard(
                        modifier = Modifier.animateItem(fadeInSpec = null, placementSpec = Motion.placement, fadeOutSpec = null),
                        groceryList = groceryList,
                        progress = listProgress[groceryList.id],
                        onClick = { onClickGroceryList(groceryList.id) },
                        onOpenMenu = { onOpenListMenu(groceryList.id) }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewMainListContainer() {
    val mockGroceryLists = listOf(
        GroceryList(name = "Weekly Groceries", listStatus = GroceryListStatus.ACTIVE),
        GroceryList(name = "Daily Groceries", listStatus = GroceryListStatus.ACTIVE),
        GroceryList(name = "Home Groceries", listStatus = GroceryListStatus.ACTIVE),
        GroceryList(name = "Dinner Groceries", listStatus = GroceryListStatus.ACTIVE),
        GroceryList(name = "Breakfast Groceries", listStatus = GroceryListStatus.ACTIVE),
        GroceryList(name = "Lunch Groceries", listStatus = GroceryListStatus.ACTIVE),
        GroceryList(name = "Party Supplies", listStatus = GroceryListStatus.DONE)
    )

    val mockGroceryListLabels = listOf(
        GroceryListLabel(name = "Urgent"),
        GroceryListLabel(name = "Favorites")
    )

    MainListContainer(
        modifier = Modifier.fillMaxSize(),
        hasActiveFilter = false,
        groceryLists = mockGroceryLists,
        listProgress = emptyMap(),
        groceryListLabels = mockGroceryListLabels,
        onClickGroceryList = { id -> println("Clicked on Grocery List with ID: $id") },
        onOpenListMenu = { id -> println("Long pressed on Grocery List with ID: $id") },
        onSearchInput = { input -> println("Search input: $input") },
        onStatusFilterChange = { status -> println("Status filter changed to: $status") },
        onLabelFilterChange = { label -> println("Label filter changed to: $label") }
    )
}

