package com.pwojtowicz.buybuddies.ui.screens.grocerylist.groceryitem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.enums.MeasurementUnit
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_background_clr_light
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_card_clr_light
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_main_color
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_text_clr_dark
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_text_primary
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_text_secondary
import java.math.BigDecimal


@Composable
fun GroceryItemRow(
    groceryListItem: GroceryListItem,
    onCheckedChange: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onUnitChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    val isPurchased = groceryListItem.purchaseStatus.toBoolean()

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isPurchased,
                onCheckedChange = onCheckedChange
            )
            Column(modifier = Modifier.weight(1f)) {
                BasicTextField(
                    value = groceryListItem.name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        color = if (isPurchased) bb_theme_text_secondary else bb_theme_text_primary,
                        textDecoration = if (isPurchased) TextDecoration.LineThrough else null
                    ),
                    cursorBrush = SolidColor(bb_theme_main_color),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .semantics { contentDescription = "Item name" }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QuantityField(
                        quantity = groceryListItem.quantity,
                        onQuantityChange = onQuantityChange
                    )
                    UnitPicker(
                        unit = groceryListItem.unit,
                        onUnitChange = onUnitChange
                    )
                }
            }
            ItemOptionsMenu(onDelete = onDelete)
        }
        HorizontalDivider(
            color = bb_theme_card_clr_light,
            modifier = Modifier.padding(start = 52.dp)
        )
    }
}

@Composable
private fun QuantityField(
    quantity: Double,
    onQuantityChange: (String) -> Unit
) {
    // Keeps partial input such as "1." while typing; the stored Double would drop the separator
    var text by remember { mutableStateOf(formatQuantity(quantity)) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(quantity, isFocused) {
        if (!isFocused) text = formatQuantity(quantity)
    }

    BasicTextField(
        value = text,
        onValueChange = { input ->
            text = input
            onQuantityChange(input.replace(',', '.'))
        },
        singleLine = true,
        textStyle = TextStyle(fontSize = 14.sp, color = bb_theme_text_secondary),
        cursorBrush = SolidColor(bb_theme_main_color),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
            .width(56.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .semantics { contentDescription = "Quantity" },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier.heightIn(min = 40.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = "Qty",
                        style = TextStyle(fontSize = 14.sp, color = bb_theme_text_secondary)
                    )
                }
                innerTextField()
            }
        }
    )
}

@Composable
private fun UnitPicker(
    unit: MeasurementUnit,
    onUnitChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .clickable(
                    onClickLabel = "Change unit",
                    role = Role.DropdownList
                ) { expanded = true }
                .heightIn(min = 40.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = unit.toShortString(),
                style = TextStyle(fontSize = 14.sp, color = bb_theme_text_secondary)
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = bb_theme_text_secondary
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(bb_theme_background_clr_light)
        ) {
            MeasurementUnit.values().forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.toShortString(), color = bb_theme_text_clr_dark) },
                    onClick = {
                        expanded = false
                        onUnitChange(option.name)
                    }
                )
            }
        }
    }
}

@Composable
private fun ItemOptionsMenu(onDelete: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { showMenu = !showMenu }) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = "More Options",
                tint = bb_theme_text_secondary
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier.background(bb_theme_background_clr_light)
        ) {
            DropdownMenuItem(
                text = { Text("Delete", color = bb_theme_text_clr_dark) },
                onClick = {
                    onDelete()
                    showMenu = false
                }
            )
        }
    }
}

private fun formatQuantity(quantity: Double): String =
    if (quantity == 0.0) "" else BigDecimal.valueOf(quantity).stripTrailingZeros().toPlainString()

@Preview(showBackground = true, widthDp = 360)
@Composable
fun GroceryItemRowPreview() {
    GroceryItemRow(
        groceryListItem = GroceryListItem(name = "Milk", quantity = 2.0, unit = MeasurementUnit.LITER),
        onCheckedChange = {},
        onNameChange = {},
        onQuantityChange = {},
        onUnitChange = {},
        onDelete = {}
    )
}
