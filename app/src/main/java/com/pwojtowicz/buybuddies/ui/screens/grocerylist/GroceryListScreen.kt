package com.pwojtowicz.buybuddies.ui.screens.grocerylist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.enums.PurchaseStatus
import com.pwojtowicz.buybuddies.ui.components.ContainerCard
import com.pwojtowicz.buybuddies.ui.components.EmptyState
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.groceryitem.GroceryItemRow
import com.pwojtowicz.buybuddies.ui.theme.Motion
import com.pwojtowicz.buybuddies.viewmodel.GroceryViewModel
import kotlinx.coroutines.launch

@Composable
fun GroceryListScreen(
    groceryListId: String,
    navController: NavHostController,
    viewModel: GroceryViewModel = hiltViewModel()
) {
    val groceryItemsList by viewModel.groceryListItems.collectAsState()
    val groceryListName by viewModel.groceryListName.collectAsState()
    val members by viewModel.members.collectAsState()
    var editedItem by remember { mutableStateOf<GroceryListItem?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val completedItems = groceryItemsList.filter { it.listId == groceryListId && it.purchaseStatus.toBoolean() }
    val activeItems = groceryItemsList.filter { it.listId == groceryListId && !it.purchaseStatus.toBoolean() }

    LaunchedEffect(Unit) {
        viewModel.setActiveGroceryListId(groceryListId)
        viewModel.fetchGroceryListName(groceryListId)
        viewModel.fetchMembers(groceryListId)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            launch { snackbarHostState.showSnackbar(message) }
        }
    }

    fun toggleItem(item: GroceryListItem) {
        viewModel.toggleGroceryItemChecked(item)
        val toggledItem = item.copy(
            purchaseStatus = PurchaseStatus.fromBoolean(!item.purchaseStatus.toBoolean())
        )
        val section = if (toggledItem.purchaseStatus.toBoolean()) "Bought" else "To buy"

        coroutineScope.launch {
            // Replace the previous message instead of queueing behind it
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "${item.name} moved to $section",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.toggleGroceryItemChecked(toggledItem)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GroceryListTopContainer(
            listName = groceryListName,
            purchasedCount = completedItems.size,
            totalCount = completedItems.size + activeItems.size,
            onBackClick = { navController.navigateUp() },
            onDeleteList = {
                viewModel.deleteList(groceryListId)
                navController.navigateUp()
            },
            onUpdateListName = { newName ->
                viewModel.updateListName(groceryListId, newName)
            },
            onAddMember = { email ->
                viewModel.addMember(email)
            },
            onDeleteMember = { email ->
                viewModel.deleteMember(groceryListId, email)
            },
            members = members
        )

        ContainerCard(
            modifier = Modifier.fillMaxSize(),
            contentPadding = 0.dp
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Bottom space keeps the last item clear of the add bar
                contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp)
            ) {
                if (activeItems.isEmpty() && completedItems.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Default.ShoppingCart,
                            title = "Nothing on this list yet",
                            message = "Type your first item below."
                        )
                    }
                }

                itemSection("To buy", activeItems, ::toggleItem) { editedItem = it }
                itemSection("Bought", completedItems, ::toggleItem) { editedItem = it }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(snackbarData = data, shape = MaterialTheme.shapes.small)
                }
                QuickAddBar(
                    onAddItem = { name ->
                        viewModel.createGroceryItem(
                            listId = groceryListId,
                            name = name,
                            quantity = 1.0
                        )
                    }
                )
            }
        }
    }

    editedItem?.let { item ->
        EditGroceryItemSheet(
            item = item,
            onSave = viewModel::updateGroceryItem,
            onDelete = { viewModel.deleteGroceryItem(item) },
            onDismiss = { editedItem = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.itemSection(
    title: String,
    items: List<GroceryListItem>,
    onToggle: (GroceryListItem) -> Unit,
    onClick: (GroceryListItem) -> Unit
) {
    if (items.isEmpty()) return

    item(key = title) {
        SectionHeader(title, Modifier.animateItem(fadeInSpec = null, placementSpec = Motion.placement, fadeOutSpec = null))
    }
    items(items, key = { it.id }) { groceryItem ->
        GroceryItemRow(
            groceryListItem = groceryItem,
            onCheckedChange = { onToggle(groceryItem) },
            onClick = { onClick(groceryItem) },
            modifier = Modifier.animateItem(fadeInSpec = null, placementSpec = Motion.placement, fadeOutSpec = null)
        )
    }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}


@Preview
@Composable
fun PreviewGroceryListScreen() {
    val navController = rememberNavController()

    GroceryListScreen(
        groceryListId = "",
        navController = navController
    )
}