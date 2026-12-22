package com.pwojtowicz.buybuddies.ui.screens.grocerylist

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.R
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.enums.MeasurementUnit
import com.pwojtowicz.buybuddies.ui.components.BBBottomSheet
import com.pwojtowicz.buybuddies.ui.components.BBFilterChip
import com.pwojtowicz.buybuddies.ui.components.BBOutlinedTextField
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.groceryitem.formatQuantity
import com.pwojtowicz.buybuddies.ui.theme.Motion

private val commonUnits = listOf(
    MeasurementUnit.PIECE,
    MeasurementUnit.KILOGRAM,
    MeasurementUnit.GRAM,
    MeasurementUnit.LITER,
    MeasurementUnit.MILLILITER,
    MeasurementUnit.PACKAGE
)

@Composable
fun EditGroceryItemSheet(
    item: GroceryListItem,
    onSave: (GroceryListItem) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(item.id) { mutableStateOf(item.name) }
    var quantity by remember(item.id) { mutableStateOf(formatQuantity(item.quantity)) }
    var unit by remember(item.id) { mutableStateOf(item.unit) }

    BBBottomSheet(onDismiss = onDismiss) { close ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Edit item", style = MaterialTheme.typography.titleLarge)
            BBOutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = "Name",
                errorText = if (name.isBlank()) "Enter an item name" else null
            )
            QuantityStepper(
                quantity = quantity,
                step = unit.quantityStep(),
                onQuantityChange = { quantity = it }
            )
            UnitChips(selected = unit, onSelect = { unit = it })
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        onDelete()
                        close()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
                Button(
                    onClick = {
                        onSave(
                            item.copy(
                                name = name.trim(),
                                quantity = quantity.toQuantity(),
                                unit = unit
                            )
                        )
                        close()
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save", modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun QuantityStepper(
    quantity: String,
    step: Double,
    onQuantityChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Quantity",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        FilledTonalIconButton(
            onClick = {
                onQuantityChange(formatQuantity((quantity.toQuantity() - step).coerceAtLeast(0.0)))
            },
            enabled = quantity.toQuantity() > 0.0
        ) {
            Icon(painterResource(R.drawable.ic_remove), contentDescription = "Less")
        }
        BasicTextField(
            value = quantity,
            onValueChange = { input ->
                if (input.all { it.isDigit() || it == '.' || it == ',' }) onQuantityChange(input)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .width(72.dp)
                .semantics { contentDescription = "Quantity" },
            decorationBox = { innerTextField ->
                if (quantity.isEmpty()) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                innerTextField()
            }
        )
        FilledTonalIconButton(
            onClick = { onQuantityChange(formatQuantity(quantity.toQuantity() + step)) }
        ) {
            Icon(Icons.Default.Add, contentDescription = "More")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitChips(
    selected: MeasurementUnit,
    onSelect: (MeasurementUnit) -> Unit
) {
    var showAll by remember { mutableStateOf(selected !in commonUnits) }
    val units = if (showAll) commonUnits + (MeasurementUnit.values().toList() - commonUnits.toSet()) else commonUnits

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(Motion.standard()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        units.forEach { unit ->
            BBFilterChip(
                text = unit.toShortString(),
                selected = unit == selected,
                onClick = { onSelect(unit) }
            )
        }
        if (!showAll) {
            BBFilterChip(text = "More", selected = false, onClick = { showAll = true })
        }
    }
}

private fun String.toQuantity(): Double = replace(',', '.').toDoubleOrNull() ?: 0.0

private fun MeasurementUnit.quantityStep(): Double = when (this) {
    MeasurementUnit.GRAM, MeasurementUnit.MILLILITER -> 50.0
    MeasurementUnit.KILOGRAM, MeasurementUnit.LITER, MeasurementUnit.POUND, MeasurementUnit.CUP -> 0.5
    else -> 1.0
}
