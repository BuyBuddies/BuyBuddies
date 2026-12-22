package com.pwojtowicz.buybuddies.ui.screens.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.ContainerCard
import com.pwojtowicz.buybuddies.ui.components.EmptyState
import com.pwojtowicz.buybuddies.ui.theme.SheetShape
import com.pwojtowicz.buybuddies.viewmodel.AuthViewModel

@Composable
fun ProfileScreen(
    navController: NavHostController,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val currentUser by authViewModel.currentUser.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        ProfileTopContainer(accountName = currentUser?.username ?: "Guest")
        ContainerCard(
            modifier = Modifier.fillMaxSize(),
            shape = SheetShape
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = NavItems.Profile.icon,
                    title = "Coming soon",
                    message = "Avatars and account options will appear here."
                )
            }
        }
    }
}
