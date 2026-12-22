package com.pwojtowicz.buybuddies.ui.screens.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.ContainerCard
import com.pwojtowicz.buybuddies.ui.components.EmptyState
import com.pwojtowicz.buybuddies.viewmodel.AuthViewModel

@Composable
fun ProfileScreen(
    navController: NavHostController,
    paddingValues: PaddingValues,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val currentUser by authViewModel.currentUser.collectAsState()

    Column(modifier = Modifier.padding(paddingValues)) {
        ProfileTopContainer(accountName = currentUser?.username ?: "Guest")
        ContainerCard(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(16.dp, 16.dp, 0.dp, 0.dp)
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
