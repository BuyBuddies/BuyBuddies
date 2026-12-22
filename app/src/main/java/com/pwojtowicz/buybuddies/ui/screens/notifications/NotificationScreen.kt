package com.pwojtowicz.buybuddies.ui.screens.notifications

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.PlaceholderScreen

@Composable
fun NotificationScreen(paddingValues: PaddingValues) {
    PlaceholderScreen(
        navItem = NavItems.Notification,
        message = "Updates about your shared lists will appear here.",
        paddingValues = paddingValues
    )
}
