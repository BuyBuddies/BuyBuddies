package com.pwojtowicz.buybuddies.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.pwojtowicz.buybuddies.ui.theme.BuyBuddiesTheme

/** Label and action of a dialog button. */
class DialogAction(
    val text: String,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun BBDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: DialogAction,
    dismissText: String? = "Cancel",
    alternative: DialogAction? = null,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = content,
        confirmButton = { DialogButton(confirm) },
        dismissButton = {
            Row {
                dismissText?.let { DialogButton(DialogAction(it, onClick = onDismiss)) }
                alternative?.let { DialogButton(it) }
            }
        }
    )
}

@Composable
private fun DialogButton(action: DialogAction) {
    TextButton(onClick = action.onClick) {
        Text(
            text = action.text,
            color = if (action.isDestructive) MaterialTheme.colorScheme.error else Color.Unspecified
        )
    }
}

@Preview
@Composable
fun BBDialogPreview() {
    BuyBuddiesTheme {
        BBDialog(
            title = "Delete list?",
            onDismiss = {},
            confirm = DialogAction("Delete", isDestructive = true) {}
        ) {
            Text("This can't be undone.")
        }
    }
}
