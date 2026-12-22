package com.pwojtowicz.buybuddies.navigation.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pwojtowicz.buybuddies.R
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.navigation.navigateToScreen
import com.pwojtowicz.buybuddies.ui.theme.BuyBuddiesTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun BottomMenu(navController: NavHostController, coroutineScope: CoroutineScope, drawerState: DrawerState){
    val screens = listOf(
        NavItems.Main,
        NavItems.Scanner,
        NavItems.Notification
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            NavigationBarItem(
                icon = { Icon(NavItems.Menu.icon, contentDescription = null) },
                label = { MenuLabel(NavItems.Menu.title) },
                selected = false,
                colors = itemColors,
                onClick = {
                    coroutineScope.launch {
                        drawerState.open()
                    }
                }
            )
            screens.forEach { screen ->
                NavigationBarItem(
                    icon = { MenuIcon(screen) },
                    label = { MenuLabel(screen.title) },
                    selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                    colors = itemColors,
                    onClick = {
                        if (currentDestination?.route != screen.route) {
                            navigateToScreen(
                                navController = navController,
                                route = screen.route
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MenuIcon(screen: NavItems) {
    if (screen == NavItems.Scanner) {
        // The core icon set has no scanner icon
        Icon(painterResource(R.drawable.ic_scanner), contentDescription = null)
    } else {
        Icon(screen.icon, contentDescription = null)
    }
}

@Composable
private fun MenuLabel(text: String) {
    Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}


@Preview
@Composable
fun BottomMenuPreview() {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    NavHost(navController, startDestination = NavItems.Main.route) {
        composable(NavItems.Main.route) {}
        composable(NavItems.GroceryList.route) {}
        composable(NavItems.Settings.route) {}
    }

    BuyBuddiesTheme {
        Surface {
            BottomMenu(navController, coroutineScope, drawerState)
        }
    }
}