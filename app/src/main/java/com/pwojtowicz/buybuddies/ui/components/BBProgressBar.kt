package com.pwojtowicz.buybuddies.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.ui.theme.Motion

/** Share of bought items. Always shown next to the count, so screen readers skip it. */
@Composable
fun BBProgressBar(
    purchasedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    val progress by animateFloatAsState(
        targetValue = if (totalCount == 0) 0f else purchasedCount / totalCount.toFloat(),
        animationSpec = Motion.standard(),
        label = "progress"
    )

    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier
            .height(6.dp)
            .clearAndSetSemantics {},
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round
    )
}
