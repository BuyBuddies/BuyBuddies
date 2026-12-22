package com.pwojtowicz.buybuddies.ui.screens.grocerylist.groceryitem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.enums.MeasurementUnit
import com.pwojtowicz.buybuddies.ui.theme.BuyBuddiesTheme
import com.pwojtowicz.buybuddies.ui.theme.Motion
import java.math.BigDecimal

@Composable
fun GroceryItemRow(
    groceryListItem: GroceryListItem,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPurchased = groceryListItem.purchaseStatus.toBoolean()

    // The background keeps rows readable while they pass over each other
    Column(modifier = modifier.background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Edit item", onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isPurchased,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.semantics { contentDescription = "${groceryListItem.name} bought" }
            )
            ItemName(
                name = groceryListItem.name,
                isPurchased = isPurchased,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )
            if (groceryListItem.quantity != 0.0) {
                Text(
                    text = "${formatQuantity(groceryListItem.quantity)} ${groceryListItem.unit.toShortString()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

/** Fades the name and draws a line through it when the item is bought. */
@Composable
private fun ItemName(
    name: String,
    isPurchased: Boolean,
    modifier: Modifier = Modifier
) {
    val color by animateColorAsState(
        targetValue = if (isPurchased) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
        animationSpec = Motion.standard(),
        label = "nameColor"
    )
    val strikeProgress by animateFloatAsState(
        targetValue = if (isPurchased) 1f else 0f,
        animationSpec = Motion.standard(),
        label = "strikeProgress"
    )
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = name,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout = it },
        modifier = modifier.drawWithContent {
            drawContent()
            layout?.takeIf { strikeProgress > 0f }?.let { text ->
                repeat(text.lineCount) { line ->
                    val y = (text.getLineTop(line) + text.getLineBottom(line)) / 2
                    val start = text.getLineLeft(line)
                    drawLine(
                        color = color,
                        start = Offset(start, y),
                        end = Offset(start + (text.getLineRight(line) - start) * strikeProgress, y),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            }
        }
    )
}

internal fun formatQuantity(quantity: Double): String =
    if (quantity == 0.0) "" else BigDecimal.valueOf(quantity).stripTrailingZeros().toPlainString()

@Preview(showBackground = true, widthDp = 360)
@Composable
fun GroceryItemRowPreview() {
    BuyBuddiesTheme {
        GroceryItemRow(
            groceryListItem = GroceryListItem(name = "Milk", quantity = 2.0, unit = MeasurementUnit.LITER),
            onCheckedChange = {},
            onClick = {}
        )
    }
}
