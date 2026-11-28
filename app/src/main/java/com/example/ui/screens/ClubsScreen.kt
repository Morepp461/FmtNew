package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FieldEditSpec
import com.example.domain.model.ClubEntity
import com.example.domain.model.FmvDocument
import com.example.ui.components.AttributeEditorRow
import com.example.ui.components.EmptySaveStateCard
import com.example.ui.components.Formatters
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ClubsScreen(
    document: FmvDocument?,
    clubs: List<ClubEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    onClubClick: (Int) -> Unit,
    onOpenSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (document == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptySaveStateCard(
                title = "No Save Loaded",
                description = "Import an .fmv save file to browse and edit clubs.",
                onOpenSaveClick = onOpenSaveClick
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search clubs by name, ID, or nation...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search clubs") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clubs_search_input")
            )
            Text(
                text = "${clubs.size} club(s) found",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (clubs.isEmpty()) {
            Text(
                text = "No structured club records found matching search.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(clubs, key = { it.id }) { club ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClubClick(club.id) }
                            .testTag("club_card_${club.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(parseColorSafe(club.primaryColorHex, MaterialTheme.colorScheme.primary))
                                )
                                Column {
                                    Text(
                                        text = club.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${club.nationName} • ${club.city} • Rep ${club.reputation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "ID ${club.id}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = Formatters.formatCurrency(club.balance),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClubDetailScreen(
    club: ClubEntity?,
    originalClub: ClubEntity?,
    strictValidation: Boolean,
    onSaveChanges: (ClubEntity, List<FieldEditSpec>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (club == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Text("Club not found in active save.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }
    val baseline = originalClub ?: club
    var isEditMode by remember(club.id) { mutableStateOf(false) }
    var draft by remember(club) { mutableStateOf(club) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(draft.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Club ID ${draft.id} • ${draft.nationName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isEditMode) {
                        FilledTonalButton(
                            onClick = { isEditMode = true },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("club_edit_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { draft = baseline; isEditMode = false }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset")
                            }
                            Button(
                                onClick = {
                                    onSaveChanges(draft, computeClubDiffs(club, draft))
                                    isEditMode = false
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("club_save_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save")
                            }
                        }
                    }
                }
            }
        }

        item { Text("Club Information", style = MaterialTheme.typography.titleMedium) }
        item { EditableStringField("Club Name", draft.name, isEditMode) { draft = draft.copy(name = it) } }
        item { EditableStringField("Nation", draft.nationName, isEditMode) { draft = draft.copy(nationName = it) } }
        item { EditableStringField("City", draft.city, isEditMode) { draft = draft.copy(city = it) } }
        item { EditableIntField("Reputation (0–10000)", draft.reputation, isEditMode) { draft = draft.copy(reputation = it) } }
        item { EditableStringField("Stadium Name", draft.stadiumName, isEditMode) { draft = draft.copy(stadiumName = it) } }
        item { EditableIntField("Stadium Capacity", draft.stadiumCapacity, isEditMode) { draft = draft.copy(stadiumCapacity = it) } }
        item { EditableStringField("Primary Colour Hex", draft.primaryColorHex, isEditMode) { draft = draft.copy(primaryColorHex = it) } }
        item { EditableStringField("Secondary Colour Hex", draft.secondaryColorHex, isEditMode) { draft = draft.copy(secondaryColorHex = it) } }
        item { EditableStringField("Club Information", draft.clubInfo, isEditMode) { draft = draft.copy(clubInfo = it) } }

        item { Text("Finances", style = MaterialTheme.typography.titleMedium) }
        item { EditableLongField("Club Balance (£)", draft.balance, isEditMode) { draft = draft.copy(balance = it) } }
        item { EditableLongField("Transfer Budget (£)", draft.transferBudget, isEditMode) { draft = draft.copy(transferBudget = it) } }
        item { EditableLongField("Wage Budget (£/wk)", draft.wageBudget, isEditMode) { draft = draft.copy(wageBudget = it) } }

        item { Text("Facilities & Youth (1–20)", style = MaterialTheme.typography.titleMedium) }
        item {
            AttributeEditorRow(
                label = "Training Facilities",
                originalValue = baseline.trainingFacilities,
                currentValue = draft.trainingFacilities,
                isEditable = isEditMode,
                strictValidation = strictValidation,
                onValueChange = { draft = draft.copy(trainingFacilities = it) },
                onReset = { draft = draft.copy(trainingFacilities = baseline.trainingFacilities) }
            )
        }
        item {
            AttributeEditorRow(
                label = "Youth Facilities",
                originalValue = baseline.youthFacilities,
                currentValue = draft.youthFacilities,
                isEditable = isEditMode,
                strictValidation = strictValidation,
                onValueChange = { draft = draft.copy(youthFacilities = it) },
                onReset = { draft = draft.copy(youthFacilities = baseline.youthFacilities) }
            )
        }
        item {
            AttributeEditorRow(
                label = "Youth Recruitment",
                originalValue = baseline.youthRecruitment,
                currentValue = draft.youthRecruitment,
                isEditable = isEditMode,
                strictValidation = strictValidation,
                onValueChange = { draft = draft.copy(youthRecruitment = it) },
                onReset = { draft = draft.copy(youthRecruitment = baseline.youthRecruitment) }
            )
        }
        item {
            AttributeEditorRow(
                label = "Junior Coaching",
                originalValue = baseline.juniorCoaching,
                currentValue = draft.juniorCoaching,
                isEditable = isEditMode,
                strictValidation = strictValidation,
                onValueChange = { draft = draft.copy(juniorCoaching = it) },
                onReset = { draft = draft.copy(juniorCoaching = baseline.juniorCoaching) }
            )
        }
    }
}

private fun parseColorSafe(hex: String, fallback: Color): Color {
    return try {
        val normalized = if (hex.startsWith("#")) hex else "#$hex"
        Color(android.graphics.Color.parseColor(normalized))
    } catch (_: Exception) {
        fallback
    }
}

private fun computeClubDiffs(old: ClubEntity, new: ClubEntity): List<FieldEditSpec> {
    val diffs = mutableListOf<FieldEditSpec>()
    fun chk(key: String, label: String, a: Any, b: Any) {
        if (a != b) diffs.add(FieldEditSpec(key, label, a.toString(), b.toString()))
    }
    chk("name", "Club Name", old.name, new.name)
    chk("nationName", "Nation", old.nationName, new.nationName)
    chk("city", "City", old.city, new.city)
    chk("reputation", "Reputation", old.reputation, new.reputation)
    chk("balance", "Club Balance", old.balance, new.balance)
    chk("transferBudget", "Transfer Budget", old.transferBudget, new.transferBudget)
    chk("wageBudget", "Wage Budget", old.wageBudget, new.wageBudget)
    chk("stadiumName", "Stadium Name", old.stadiumName, new.stadiumName)
    chk("stadiumCapacity", "Stadium Capacity", old.stadiumCapacity, new.stadiumCapacity)
    chk("trainingFacilities", "Training Facilities", old.trainingFacilities, new.trainingFacilities)
    chk("youthFacilities", "Youth Facilities", old.youthFacilities, new.youthFacilities)
    chk("youthRecruitment", "Youth Recruitment", old.youthRecruitment, new.youthRecruitment)
    chk("juniorCoaching", "Junior Coaching", old.juniorCoaching, new.juniorCoaching)
    chk("primaryColorHex", "Primary Colour", old.primaryColorHex, new.primaryColorHex)
    chk("secondaryColorHex", "Secondary Colour", old.secondaryColorHex, new.secondaryColorHex)
    chk("clubInfo", "Club Info", old.clubInfo, new.clubInfo)
    return diffs
}
