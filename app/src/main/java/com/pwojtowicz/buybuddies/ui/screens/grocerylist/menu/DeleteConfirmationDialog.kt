package com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.pwojtowicz.buybuddies.ui.components.BBDialog
import com.pwojtowicz.buybuddies.ui.components.DialogAction

@Composable
fun DeleteConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    BBDialog(
        title = "Delete list?",
        onDismiss = onDismiss,
        confirm = DialogAction("Delete", isDestructive = true, onClick = onConfirm)
    ) {
        Text("The list and all its items will be deleted. This can't be undone.")
    }
}
