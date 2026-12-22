package com.pwojtowicz.buybuddies.ui.screens.grocerylist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_card_clr_light
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_error
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_text_primary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroceryListMenuSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onMarkAsDone: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    if (isVisible) {
        ModalBottomSheet(
            containerColor = bb_theme_card_clr_light,
            scrimColor = Color(0x33000000),
            onDismissRequest = onDismiss
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                MenuAction(
                    text = "Edit name",
                    icon = Icons.Default.Edit,
                    onClick = {
                        onEdit()
                        onDismiss()
                    }
                )

                MenuAction(
                    text = "Mark as done",
                    icon = Icons.Default.Check,
                    onClick = {
                        onMarkAsDone()
                        onDismiss()
                    }
                )

                MenuAction(
                    text = "Share",
                    icon = Icons.Default.Share,
                    onClick = {
                        onShare()
                        onDismiss()
                    }
                )

                MenuAction(
                    text = "Delete",
                    icon = Icons.Default.Delete,
                    color = bb_theme_error,
                    onClick = {
                        onDelete()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun MenuAction(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    color: Color = bb_theme_text_primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}
