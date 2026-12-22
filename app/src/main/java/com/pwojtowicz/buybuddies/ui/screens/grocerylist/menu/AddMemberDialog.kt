package com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.pwojtowicz.buybuddies.ui.components.BBDialog
import com.pwojtowicz.buybuddies.ui.components.BBOutlinedTextField
import com.pwojtowicz.buybuddies.ui.components.DialogAction

@Composable
fun AddMemberDialog(
    onDismiss: () -> Unit,
    onAddMember: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    BBDialog(
        title = "Add member",
        onDismiss = onDismiss,
        confirm = DialogAction("Add") {
            if (email.isBlank()) {
                isError = true
            } else {
                onAddMember(email)
                onDismiss()
            }
        }
    ) {
        BBOutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                isError = false
            },
            label = "Email",
            errorText = if (isError) "Enter an email address" else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
    }
}
