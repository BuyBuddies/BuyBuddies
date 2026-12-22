package com.pwojtowicz.buybuddies.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.theme.BuyBuddiesTheme
import com.pwojtowicz.buybuddies.ui.theme.SheetShape

/** Shared layout for screens whose content is not built yet. */
@Composable
fun PlaceholderScreen(
    navItem: NavItems,
    message: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Text(
            text = navItem.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
        ContainerCard(
            modifier = Modifier.fillMaxSize(),
            shape = SheetShape
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = navItem.icon,
                    title = "Coming soon",
                    message = message
                )
            }
        }
    }
}

@Preview
@Composable
fun PlaceholderScreenPreview() {
    BuyBuddiesTheme {
        PlaceholderScreen(
            navItem = NavItems.Settings,
            message = "App settings will appear here."
        )
    }
}
