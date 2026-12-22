package com.pwojtowicz.buybuddies.ui.screens.scanner

import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.components.PlaceholderScreen

@Composable
fun ScannerScreen() {
    PlaceholderScreen(
        navItem = NavItems.Scanner,
        message = "Scan a barcode to add an item to a list."
    )
}
