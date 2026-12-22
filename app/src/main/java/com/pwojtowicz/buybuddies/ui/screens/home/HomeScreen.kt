package com.pwojtowicz.buybuddies.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.pwojtowicz.buybuddies.ui.screens.home.container.MainListContainer
import com.pwojtowicz.buybuddies.viewmodel.AuthViewModel
import com.pwojtowicz.buybuddies.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    navController: NavHostController,
    paddingValues: PaddingValues,
    viewModel: HomeViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val filteredGroceryLists by viewModel.filteredGroceryLists.collectAsState()
    val groceryListLabels by viewModel.groceryListLabels.collectAsState()

    val currentUser by authViewModel.currentUser.collectAsState()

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
            .padding(paddingValues)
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

        GroceryListAddFAB(
            onClick = { viewModel.setShowCardVisibility(true) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )

        AddGroceryList(
            isVisible = uiState.showCard,
            onDismiss = { viewModel.setShowCardVisibility(false) },
            onCreateList = { listName ->
                viewModel.viewModelScope.launch {
                    viewModel.createGroceryList(listName)
                }
                viewModel.setShowCardVisibility(false)
            }
        )

        GroceryListMenuSheet(
            isVisible = uiState.showMenuSheet,
            onDismiss = { viewModel.setShowMenuSheetVisibility(false) },
            onEdit = {},
            onMarkAsDone = {},
            onDelete = {
                viewModel.deleteGroceryListById(uiState.longPressedListId)
            },
            onShare = {}
        )
    }
}


@Preview
@Composable
fun PreviewHomeScreen() {
    val paddingValues = PaddingValues(30.dp)
    val navController = rememberNavController()

    HomeScreen(
        navController = navController,
        paddingValues = paddingValues
    )
}
