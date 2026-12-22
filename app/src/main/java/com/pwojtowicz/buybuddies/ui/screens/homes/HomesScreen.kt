package com.pwojtowicz.buybuddies.ui.screens.homes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.PlaceholderScreen

@Composable
fun HomesScreen(paddingValues: PaddingValues) {
    PlaceholderScreen(
        navItem = NavItems.Home,
        message = "Homes you share with others will appear here.",
        paddingValues = paddingValues
    )
}
