package com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.pwojtowicz.buybuddies.ui.components.BBDialog
import com.pwojtowicz.buybuddies.ui.components.BBOutlinedTextField
import com.pwojtowicz.buybuddies.ui.components.DialogAction

@Composable
fun EditListNameDialog(
    currentName: String,
    onUpdateName: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf(currentName) }
    var isError by remember { mutableStateOf(false) }

    BBDialog(
        title = "Edit list name",
        onDismiss = onDismiss,
        confirm = DialogAction("Save") {
            if (newName.isBlank()) {
                isError = true
            } else {
                onUpdateName(newName)
                onDismiss()
            }
        }
    ) {
        BBOutlinedTextField(
            value = newName,
            onValueChange = {
                newName = it
                isError = false
            },
            label = "List name",
            errorText = if (isError) "Enter a list name" else null
        )
    }
}
