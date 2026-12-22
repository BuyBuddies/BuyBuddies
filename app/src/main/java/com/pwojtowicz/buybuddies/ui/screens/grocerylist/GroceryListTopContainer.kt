package com.pwojtowicz.buybuddies.ui.screens.grocerylist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pwojtowicz.buybuddies.R
import com.pwojtowicz.buybuddies.ui.components.user.ProfilePicture
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu.AddMemberDialog
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu.DeleteConfirmationDialog
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu.EditListNameDialog
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu.ListOptionsMenu
import com.pwojtowicz.buybuddies.ui.screens.grocerylist.menu.MemberManagementDialog

@Composable
fun GroceryListTopContainer(
    listName: String,
    purchasedCount: Int,
    totalCount: Int,
    onBackClick: () -> Unit,
    onProfileClick: () -> Unit,
    onDeleteList: () -> Unit,
    onUpdateListName: (String) -> Unit,
    onAddMember: (String) -> Unit,
    onDeleteMember: (String) -> Unit,
    members: List<String>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }
        ListTitle(
            listName = listName,
            purchasedCount = purchasedCount,
            totalCount = totalCount,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        )
        IconButton(onClick = onProfileClick) {
            ProfilePicture(height = 32.dp, width = 32.dp)
        }
        ListOptions(
            listName = listName,
            onDeleteList = onDeleteList,
            onUpdateListName = onUpdateListName,
            onAddMember = onAddMember,
            onDeleteMember = onDeleteMember,
            members = members
        )
    }
}

@Composable
private fun ListOptions(
    listName: String,
    onDeleteList: () -> Unit,
    onUpdateListName: (String) -> Unit,
    onAddMember: (String) -> Unit,
    onDeleteMember: (String) -> Unit,
    members: List<String>
) {
    var showMenu by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    ListOptionsMenu(
        showMenu = showMenu,
        onShowMenuChange = { showMenu = it },
        onEditClick = { showEditDialog = true },
        onDeleteClick = { showDeleteConfirmation = true },
        onAddMemberClick = { showAddMemberDialog = true },
        onManageMembersClick = { showMembersDialog = true }
    )

    // Dialogs
    if (showDeleteConfirmation) {
        DeleteConfirmationDialog(
            onConfirm = {
                onDeleteList()
                showDeleteConfirmation = false
            },
            onDismiss = { showDeleteConfirmation = false }
        )
    }

    if (showEditDialog) {
        EditListNameDialog(
            currentName = listName,
            onUpdateName = onUpdateListName,
            onDismiss = { showEditDialog = false }
        )
    }

    if (showAddMemberDialog) {
        AddMemberDialog(
            onAddMember = onAddMember,
            onDismiss = { showAddMemberDialog = false }
        )
    }

    if (showMembersDialog) {
        MemberManagementDialog(
            members = members,
            onDeleteMember = onDeleteMember,
            onDismiss = { showMembersDialog = false }
        )
    }
}

@Composable
private fun ListTitle(
    listName: String,
    purchasedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = listName,
            fontFamily = FontFamily(Font(R.font.museo_moderno_regular)),
            fontSize = 22.sp,
            lineHeight = 28.sp,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (totalCount > 0) {
            Text(
                text = "$purchasedCount of $totalCount bought",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
        }
    }
}


@Composable
fun UnsavedChangesDialog(
    onConfirm: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unsaved Changes") },
        text = { Text("You have unsaved changes. What would you like to do?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDiscard) {
                    Text("Discard", color = Color.White)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White)
                }
            }
        }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF009688)
@Composable
fun GroceryListTopContainerPreview() {
    GroceryListTopContainer(
        listName = "List Name",
        purchasedCount = 2,
        totalCount = 7,
        onBackClick = {},
        onProfileClick = {},
        onDeleteList = {},
        onUpdateListName = {},
        onAddMember = {},
        onDeleteMember = {},
        members = emptyList()
    )
}
