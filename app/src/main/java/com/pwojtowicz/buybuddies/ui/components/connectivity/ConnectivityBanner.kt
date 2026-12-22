package com.pwojtowicz.buybuddies.ui.components.connectivity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.ui.theme.Motion

@Composable
fun ConnectivityBanner(
    isConnected: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !isConnected,
        enter = expandVertically(Motion.standard()),
        exit = shrinkVertically(Motion.standard()),
        modifier = modifier
    ) {
        Text(
            text = "You're offline. Changes are saved on this phone.",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onError,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.error)
                .statusBarsPadding()
                .padding(8.dp)
        )
    }
}
