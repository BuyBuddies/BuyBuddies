package com.pwojtowicz.buybuddies.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.ui.components.user.UserProfileButton

@Composable
fun HomeTopContainer(
    modifier: Modifier,
    username: String,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ){
        UserProfileButton(
            username = username,
            onClick = onProfileClick,
            modifier = Modifier.weight(1f)
        )
        BuyBuddiesLogo(height = 56.dp)
    }
}

@Preview
@Composable
fun HomeTopContainerPreview() {
        HomeTopContainer(
            modifier = Modifier,
            username = "testName",
            onProfileClick = {}
        )
}
