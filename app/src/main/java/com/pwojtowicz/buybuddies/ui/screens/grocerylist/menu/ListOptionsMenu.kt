package com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun ListOptionsMenu(
    showMenu: Boolean,
    onShowMenuChange: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAddMemberClick: () -> Unit,
    onManageMembersClick: () -> Unit
) {
    Box {
        IconButton(
            onClick = { onShowMenuChange(true) }
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "List options",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { onShowMenuChange(false) }
        ) {
            ListMenuItem(
                text = "Edit list name",
                icon = Icons.Default.Edit,
                onClick = {
                    onShowMenuChange(false)
                    onEditClick()
                }
            )
            ListMenuItem(
                text = "Delete list",
                icon = Icons.Default.Delete,
                onClick = {
                    onShowMenuChange(false)
                    onDeleteClick()
                }
            )
            ListMenuItem(
                text = "Add member",
                icon = Icons.Default.Add,
                onClick = {
                    onShowMenuChange(false)
                    onAddMemberClick()
                }
            )
            ListMenuItem(
                text = "Manage members",
                icon = Icons.Default.Person,
                onClick = {
                    onShowMenuChange(false)
                    onManageMembersClick()
                }
            )
        }
    }
}