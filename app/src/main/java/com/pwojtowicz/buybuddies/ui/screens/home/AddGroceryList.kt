package com.pwojtowicz.buybuddies.ui.screens.home


import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.ui.components.BBBottomSheet
import com.pwojtowicz.buybuddies.ui.components.BBOutlinedTextField
import com.pwojtowicz.buybuddies.ui.theme.BuyBuddiesTheme

@Composable
fun AddGroceryList(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onCreateList: (String) -> Unit
) {
    var listName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    // Reset state when sheet closes
    LaunchedEffect(isVisible) {
        if (!isVisible) {
            listName = ""
            selectedType = ""
            isError = false
        }
    }


    if (isVisible) {
        BBBottomSheet(onDismiss = onDismiss) { close ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(
                        start = 24.dp,
                        top = 4.dp,
                        end = 24.dp,
                        bottom = 24.dp
                    )
            ) {
                Text(
                    text = "New list",
                    modifier = Modifier.padding(bottom = 16.dp),
                    style = MaterialTheme.typography.titleLarge
                )

                BBOutlinedTextField(
                    value = listName,
                    onValueChange = { newValue ->
                        listName = newValue
                        isError = newValue.isEmpty()
                    },
                    label = "List name",
                    errorText = if (isError) "Enter a list name" else null
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = close,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            if (listName.isBlank()) {
                                isError = true
                            } else {
                                onCreateList(listName)
                                close()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Create list")
                    }
                }
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun GroceryListCreationCardPreview() {
    val onCreateList: (String) -> Unit = { }
    BuyBuddiesTheme {
        AddGroceryList(
            isVisible = true,
            onDismiss = {},
            onCreateList = onCreateList,
        )
    }
}