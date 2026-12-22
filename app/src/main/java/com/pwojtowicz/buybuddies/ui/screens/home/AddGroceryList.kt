package com.pwojtowicz.buybuddies.ui.screens.home


import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pwojtowicz.buybuddies.ui.components.BBOutlinedTextField
import com.pwojtowicz.buybuddies.ui.theme.BuyBuddiesTheme
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_card_clr_light
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_text_clr_dark
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalMaterial3Api::class)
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
        ModalBottomSheet(
            // Open fully so the buttons are never below the fold
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = bb_theme_card_clr_light,
            scrimColor = Color(0x33000000),
            onDismissRequest = {
                onDismiss()
            }
        ) {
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
                    style = TextStyle(
                        color = bb_theme_text_clr_dark,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                BBOutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    value = listName,
                    onValueChange = { newValue ->
                        listName = newValue
                        isError = newValue.isEmpty()
                    },
                    isError = isError,
                    label = { Text(if (isError) "List name - required" else "List name") }
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                        },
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
                                onDismiss()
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