package com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.pwojtowicz.buybuddies.ui.components.BBDialog
import com.pwojtowicz.buybuddies.ui.components.DialogAction

@Composable
fun MemberManagementDialog(
    members: List<String>,
    onDismiss: () -> Unit,
    onDeleteMember: (String) -> Unit
) {
    BBDialog(
        title = "List members",
        onDismiss = onDismiss,
        confirm = DialogAction("Close", onClick = onDismiss),
        dismissText = null
    ) {
        LazyColumn {
            items(members) { email ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = email, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onDeleteMember(email) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove $email"
                        )
                    }
                }
            }
        }
    }
}
