package com.pwojtowicz.buybuddies.ui.screens.types

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.PlaceholderScreen

@Composable
fun TypesScreen(paddingValues: PaddingValues) {
    PlaceholderScreen(
        navItem = NavItems.Type,
        message = "Organise your lists by type here.",
        paddingValues = paddingValues
    )
}
