package com.pwojtowicz.buybuddies.navigation.menu.menudrawer


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.navigation.NavRoute
import com.pwojtowicz.buybuddies.navigation.navigateToScreen
import com.pwojtowicz.buybuddies.ui.components.BBDialog
import com.pwojtowicz.buybuddies.ui.components.DialogAction
import com.pwojtowicz.buybuddies.viewmodel.AuthViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun MenuDrawer(
    navController: NavHostController,
    drawerState: DrawerState,
    authViewModel: AuthViewModel,
) {
    val coroutineScope = rememberCoroutineScope()
    val currentUser = authViewModel.getCurrentUser()
    val isGuestMode = authViewModel.isGuestMode()
    var showUnsentWarning by remember { mutableStateOf(false) }

    fun signOut() {
        authViewModel.signOut()
        navController.navigate(NavRoute.Auth.route) {
            popUpTo(NavRoute.Main.route) { inclusive = true }
        }
    }

    if (showUnsentWarning) {
        BBDialog(
            title = "Sign out and lose changes?",
            onDismiss = { showUnsentWarning = false },
            confirm = DialogAction("Sign out", isDestructive = true) {
                showUnsentWarning = false
                signOut()
            }
        ) {
            Text("Some changes aren't synced yet. Signing out deletes them from this phone.")
        }
    }

    Surface(
        modifier = Modifier
            .width(280.dp)
            .fillMaxHeight(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            MenuDrawerProfile(
                onLogout = {
                    coroutineScope.launch {
                        if (authViewModel.sendUnsentChanges()) signOut() else showUnsentWarning = true
                    }
                },
                onNavToProfile = {
                    if(currentUser != null) {
                        navigateToScreenFromDrawer(
                            navController,
                            NavItems.Profile.route,
                            drawerState,
                            coroutineScope
                        )
                    } else {
                        signOut()
                    }
                },
                isGuestMode = isGuestMode,
                username = currentUser?.username ?: "Sign In",
            )
            MenuDrawerItem(
                navItem = NavItems.Home,
                navController = navController,
                drawerState = drawerState,
                coroutineScope = coroutineScope
            )
            MenuDrawerItem(
                navItem = NavItems.Type,
                navController = navController,
                drawerState = drawerState,
                coroutineScope = coroutineScope
            )
            MenuDrawerItem(
                navItem = NavItems.Depot,
                navController = navController,
                drawerState = drawerState,
                coroutineScope = coroutineScope
            )

            MenuDrawerItem(
                navItem = NavItems.Settings,
                navController = navController,
                drawerState = drawerState,
                coroutineScope = coroutineScope
            )
            MenuDrawerItem(
                navItem = NavItems.Info,
                navController = navController,
                drawerState = drawerState,
                coroutineScope = coroutineScope
            )
        }
    }
}



fun navigateToScreenFromDrawer(
    navController: NavHostController,
    route: String,
    drawerState: DrawerState,
    coroutineScope: CoroutineScope
) {
    navigateToScreen(
        navController = navController,
        route = route
    )
    coroutineScope.launch {
        drawerState.close()
    }
}


@Preview(showBackground = true, widthDp = 200)
@Composable
fun MenuDrawerPreview() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    MaterialTheme {
        Surface {
            MenuDrawer(
                navController,
                drawerState,
                hiltViewModel()
            )
        }
    }
}