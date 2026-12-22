package com.pwojtowicz.buybuddies.ui.screens.info

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.PlaceholderScreen

@Composable
fun InfoScreen(paddingValues: PaddingValues) {
    PlaceholderScreen(
        navItem = NavItems.Info,
        message = "Information about BuyBuddies will appear here.",
        paddingValues = paddingValues
    )
}
