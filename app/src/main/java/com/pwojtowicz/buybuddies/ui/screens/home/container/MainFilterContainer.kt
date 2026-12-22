package com.pwojtowicz.buybuddies.ui.screens.home.container

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pwojtowicz.buybuddies.data.entity.GroceryListLabel
import com.pwojtowicz.buybuddies.data.entity.GroceryListStatus
import com.pwojtowicz.buybuddies.ui.components.SearchInputBar
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_main_dark
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_text_clr_white
import com.pwojtowicz.buybuddies.ui.theme.bb_theme_text_primary

@Composable
fun MainFilterContainer(
    onSearchInput: (String) -> Unit,
    onStatusFilterChange: (GroceryListStatus?) -> Unit,
    onLabelFilterChange: (GroceryListLabel?) -> Unit,
    groceryListLabels: List<GroceryListLabel>
) {
    var selectedStatus by remember { mutableStateOf<GroceryListStatus?>(null) }
    var selectedLabel by remember { mutableStateOf<GroceryListLabel?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
    ) {
        SearchInputBar(onSearchInput = onSearchInput)

        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            (listOf(null) + GroceryListStatus.values()).forEach { status ->
                ListFilterChip(
                    text = status?.displayName() ?: "All",
                    selected = selectedStatus == status,
                    onClick = {
                        selectedStatus = status
                        onStatusFilterChange(status)
                    }
                )
            }

            if (groceryListLabels.isNotEmpty()) {
                VerticalDivider(modifier = Modifier.height(24.dp))
            }
            groceryListLabels.forEach { label ->
                ListFilterChip(
                    text = label.name,
                    selected = selectedLabel?.id == label.id,
                    onClick = {
                        selectedLabel = if (selectedLabel?.id == label.id) null else label
                        onLabelFilterChange(selectedLabel)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        colors = FilterChipDefaults.filterChipColors(
            labelColor = bb_theme_text_primary,
            selectedContainerColor = bb_theme_main_dark,
            selectedLabelColor = bb_theme_text_clr_white
        )
    )
}

internal fun GroceryListStatus.displayName(): String =
    name.lowercase().replaceFirstChar { it.uppercase() }
