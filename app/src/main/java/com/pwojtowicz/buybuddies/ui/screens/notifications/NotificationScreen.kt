package com.pwojtowicz.buybuddies.ui.screens.notifications

import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.PlaceholderScreen

@Composable
fun NotificationScreen() {
    PlaceholderScreen(
        navItem = NavItems.Notification,
        message = "Updates about your shared lists will appear here."
    )
}
