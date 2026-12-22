package com.pwojtowicz.buybuddies.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pwojtowicz.buybuddies.R
import com.pwojtowicz.buybuddies.navigation.NavItems
import com.pwojtowicz.buybuddies.ui.theme.BuyBuddiesTheme

/** Shared layout for screens whose content is not built yet. */
@Composable
fun PlaceholderScreen(
    navItem: NavItems,
    message: String,
    paddingValues: PaddingValues
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        Text(
            text = navItem.title,
            fontFamily = FontFamily(Font(R.font.museo_moderno_regular)),
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
        ContainerCard(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(16.dp, 16.dp, 0.dp, 0.dp)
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
            message = "App settings will appear here.",
            paddingValues = PaddingValues(0.dp)
        )
    }
}
