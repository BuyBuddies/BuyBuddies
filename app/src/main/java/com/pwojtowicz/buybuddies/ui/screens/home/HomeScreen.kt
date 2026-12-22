package com.pwojtowicz.buybuddies.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.navigation.NavRoute
import com.pwojtowicz.buybuddies.navigation.navigateToScreen
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.GroceryListMenuSheet
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu.DeleteConfirmationDialog
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu.EditListNameDialog
import com.pwojtowicz.buybuddies.ui.screens.home.container.MainListContainer
import com.pwojtowicz.buybuddies.viewmodel.AuthViewModel
import com.pwojtowicz.buybuddies.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    navController: NavHostController,
    viewModel: HomeViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val filteredGroceryLists by viewModel.filteredGroceryLists.collectAsState()
    val groceryListLabels by viewModel.groceryListLabels.collectAsState()

    val currentUser by authViewModel.currentUser.collectAsState()
    val listProgress by viewModel.listProgress.collectAsState()
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val menuList = filteredGroceryLists.find { it.id == uiState.longPressedListId }

//    val localFocusManager = LocalFocusManager.current

    LaunchedEffect(uiState.newListId) {
        uiState.newListId?.let {
            navigateToScreen(
                navController = navController,
                route = "${NavItems.GroceryList.route}/$it"
            )
            viewModel.resetNewListId()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshGroceryLists()
    }

    uiState.error?.let { error ->
        LaunchedEffect(error) {
            // TODO ERROR SNACK BAR
            viewModel.clearError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HomeTopContainer(
                modifier = Modifier,
                username = currentUser?.username ?: "Sign In",
                onProfileClick = {
                    if(currentUser != null) {
                        navigateToScreen(
                            navController = navController,
                            route = NavItems.Profile.route
                        )
                    } else {
                        authViewModel.signOut()
                        navController.navigate(NavRoute.Auth.route) {
                            popUpTo(NavRoute.Main.route) { inclusive = true }
                        }
                    }
                }
            )
            MainListContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                hasActiveFilter = uiState.searchText.isNotEmpty() ||
                    uiState.selectedStatus != null ||
                    uiState.selectedLabel != null,
                groceryLists = filteredGroceryLists,
                listProgress = listProgress,
                groceryListLabels = groceryListLabels,
                onClickGroceryList = { groceryListId ->
                    viewModel.setShowCardVisibility(false)
                    viewModel.viewModelScope.launch {
                        navigateToScreen(
                            navController = navController,
                            route = "${NavItems.GroceryList.route}/$groceryListId"
                        )
                    }
                },
                onOpenListMenu = { groceryListId ->
                    viewModel.setShowMenuSheetVisibility(true)
                    viewModel.setLongPressedGroceryList(groceryListId)
                },
                onSearchInput = viewModel::setSearchText,
                onStatusFilterChange = viewModel::setSelectedStatus,
                onLabelFilterChange = viewModel::setSelectedLabel
            )
        }

        ExtendedFloatingActionButton(
            text = { Text("New list") },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            onClick = { viewModel.setShowCardVisibility(true) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )

        AddGroceryList(
            isVisible = uiState.showCard,
            onDismiss = { viewModel.setShowCardVisibility(false) },
            onCreateList = { viewModel.createGroceryList(it) }
        )

        GroceryListMenuSheet(
            isVisible = uiState.showMenuSheet,
            onDismiss = { viewModel.setShowMenuSheetVisibility(false) },
            onEdit = { showEditDialog = true },
            onDelete = { showDeleteDialog = true }
        )

        if (showEditDialog) {
            EditListNameDialog(
                currentName = menuList?.name.orEmpty(),
                onUpdateName = { viewModel.updateListName(uiState.longPressedListId, it) },
                onDismiss = { showEditDialog = false }
            )
        }

        if (showDeleteDialog) {
            DeleteConfirmationDialog(
                onConfirm = {
                    viewModel.deleteGroceryListById(uiState.longPressedListId)
                    showDeleteDialog = false
                },
                onDismiss = { showDeleteDialog = false }
            )
        }
    }
}


@Preview
@Composable
fun PreviewHomeScreen() {
    val navController = rememberNavController()

    HomeScreen(
        navController = navController
    )
}
