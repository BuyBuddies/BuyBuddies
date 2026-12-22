package com.pwojtowicz.buybuddies.ui.screens.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.PlaceholderScreen

@Composable
fun SettingsScreen(paddingValues: PaddingValues) {
    PlaceholderScreen(
        navItem = NavItems.Settings,
        message = "App settings will appear here.",
        paddingValues = paddingValues
    )
}
