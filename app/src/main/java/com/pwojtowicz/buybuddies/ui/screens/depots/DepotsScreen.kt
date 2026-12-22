package com.pwojtowicz.buybuddies.ui.screens.depots

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.PlaceholderScreen

@Composable
fun DepotsScreen(paddingValues: PaddingValues) {
    PlaceholderScreen(
        navItem = NavItems.Depot,
        message = "Track what you already have at home here.",
        paddingValues = paddingValues
    )
}
