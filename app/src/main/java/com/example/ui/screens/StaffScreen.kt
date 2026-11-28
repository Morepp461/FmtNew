package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FieldEditSpec
import com.example.domain.model.FmvDocument
import com.example.domain.model.StaffEntity
import com.example.ui.components.AttributeEditorRow
import com.example.ui.components.EmptySaveStateCard
import com.example.ui.components.Formatters
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun StaffScreen(
    document: FmvDocument?,
    staffList: List<StaffEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    onStaffClick: (Int) -> Unit,
    onOpenSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (document == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptySaveStateCard(
                title = "No Save Loaded",
                description = "Import an .fmv save file to browse and edit coaching & scouting staff.",
                onOpenSaveClick = onOpenSaveClick
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search staff by name, ID, or role...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search staff") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("staff_search_input")
            )
            Text("${staffList.size} staff member(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(staffList, key = { it.id }) { staff ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStaffClick(staff.id) }
                        .testTag("staff_card_${staff.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(staff.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${staff.jobRole} • ${staff.currentClubName} • ${staff.nationality}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ID ${staff.id}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.secondary)
                            Text("${Formatters.formatCurrency(staff.wagePerWeek.toLong())}/wk", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StaffDetailScreen(
    staff: StaffEntity?,
    originalStaff: StaffEntity?,
    strictValidation: Boolean,
    onSaveChanges: (StaffEntity, List<FieldEditSpec>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (staff == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Text("Staff record not found.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }
    val baseline = originalStaff ?: staff
    var isEditMode by remember(staff.id) { mutableStateOf(false) }
    var draft by remember(staff) { mutableStateOf(staff) }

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
                        Text(draft.fullName, style = MaterialTheme.typography.titleLarge)
                        Text("${draft.jobRole} • ${draft.currentClubName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!isEditMode) {
                        FilledTonalButton(onClick = { isEditMode = true }, modifier = Modifier.minimumInteractiveComponentSize().testTag("staff_edit_button")) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { draft = baseline; isEditMode = false }) { Icon(Icons.Default.Refresh, contentDescription = "Reset") }
                            Button(
                                onClick = {
                                    onSaveChanges(draft, computeStaffDiffs(staff, draft))
                                    isEditMode = false
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("staff_save_button")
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

        item { Text("Identity & Contract", style = MaterialTheme.typography.titleMedium) }
        item { EditableStringField("Full Name", draft.fullName, isEditMode) { draft = draft.copy(fullName = it) } }
        item { EditableStringField("Nationality", draft.nationality, isEditMode) { draft = draft.copy(nationality = it) } }
        item { EditableStringField("Date of Birth", draft.dateOfBirth, isEditMode) { draft = draft.copy(dateOfBirth = it) } }
        item { EditableStringField("Current Club", draft.currentClubName, isEditMode) { draft = draft.copy(currentClubName = it) } }
        item { EditableStringField("Job Role", draft.jobRole, isEditMode) { draft = draft.copy(jobRole = it) } }
        item { EditableIntField("Reputation", draft.reputation, isEditMode) { draft = draft.copy(reputation = it) } }
        item { EditableIntField("Weekly Wage (£)", draft.wagePerWeek, isEditMode) { draft = draft.copy(wagePerWeek = it) } }
        item { EditableStringField("Contract Start", draft.contractStart, isEditMode) { draft = draft.copy(contractStart = it) } }
        item { EditableStringField("Contract End", draft.contractEnd, isEditMode) { draft = draft.copy(contractEnd = it) } }

        item { Text("Coaching Attributes", style = MaterialTheme.typography.titleMedium) }
        item { AttributeEditorRow("Attacking", baseline.coachingAttacking, draft.coachingAttacking, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(coachingAttacking = it) }, onReset = { draft = draft.copy(coachingAttacking = baseline.coachingAttacking) }) }
        item { AttributeEditorRow("Defending", baseline.coachingDefending, draft.coachingDefending, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(coachingDefending = it) }, onReset = { draft = draft.copy(coachingDefending = baseline.coachingDefending) }) }
        item { AttributeEditorRow("Fitness", baseline.coachingFitness, draft.coachingFitness, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(coachingFitness = it) }, onReset = { draft = draft.copy(coachingFitness = baseline.coachingFitness) }) }
        item { AttributeEditorRow("Goalkeeping", baseline.coachingGoalkeeping, draft.coachingGoalkeeping, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(coachingGoalkeeping = it) }, onReset = { draft = draft.copy(coachingGoalkeeping = baseline.coachingGoalkeeping) }) }
        item { AttributeEditorRow("Mental", baseline.coachingMental, draft.coachingMental, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(coachingMental = it) }, onReset = { draft = draft.copy(coachingMental = baseline.coachingMental) }) }
        item { AttributeEditorRow("Tactical", baseline.coachingTactical, draft.coachingTactical, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(coachingTactical = it) }, onReset = { draft = draft.copy(coachingTactical = baseline.coachingTactical) }) }
        item { AttributeEditorRow("Technical", baseline.coachingTechnical, draft.coachingTechnical, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(coachingTechnical = it) }, onReset = { draft = draft.copy(coachingTechnical = baseline.coachingTechnical) }) }
        item { AttributeEditorRow("Working With Youngsters", baseline.coachingYoungsters, draft.coachingYoungsters, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(coachingYoungsters = it) }, onReset = { draft = draft.copy(coachingYoungsters = baseline.coachingYoungsters) }) }

        item { Text("Mental & Knowledge", style = MaterialTheme.typography.titleMedium) }
        item { AttributeEditorRow("Determination", baseline.mentalDetermination, draft.mentalDetermination, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(mentalDetermination = it) }, onReset = { draft = draft.copy(mentalDetermination = baseline.mentalDetermination) }) }
        item { AttributeEditorRow("Level of Discipline", baseline.mentalDiscipline, draft.mentalDiscipline, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(mentalDiscipline = it) }, onReset = { draft = draft.copy(mentalDiscipline = baseline.mentalDiscipline) }) }
        item { AttributeEditorRow("Motivating", baseline.mentalMotivating, draft.mentalMotivating, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(mentalMotivating = it) }, onReset = { draft = draft.copy(mentalMotivating = baseline.mentalMotivating) }) }
        item { AttributeEditorRow("Judging Player Ability", baseline.knowledgeJudgingAbility, draft.knowledgeJudgingAbility, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(knowledgeJudgingAbility = it) }, onReset = { draft = draft.copy(knowledgeJudgingAbility = baseline.knowledgeJudgingAbility) }) }
        item { AttributeEditorRow("Judging Player Potential", baseline.knowledgeJudgingPotential, draft.knowledgeJudgingPotential, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(knowledgeJudgingPotential = it) }, onReset = { draft = draft.copy(knowledgeJudgingPotential = baseline.knowledgeJudgingPotential) }) }
        item { AttributeEditorRow("Tactical Knowledge", baseline.knowledgeTactical, draft.knowledgeTactical, isEditMode, strictValidation = strictValidation, onValueChange = { draft = draft.copy(knowledgeTactical = it) }, onReset = { draft = draft.copy(knowledgeTactical = baseline.knowledgeTactical) }) }
    }
}

private fun computeStaffDiffs(old: StaffEntity, new: StaffEntity): List<FieldEditSpec> {
    val diffs = mutableListOf<FieldEditSpec>()
    fun chk(k: String, l: String, a: Any, b: Any) { if (a != b) diffs.add(FieldEditSpec(k, l, a.toString(), b.toString())) }
    chk("fullName", "Full Name", old.fullName, new.fullName)
    chk("nationality", "Nationality", old.nationality, new.nationality)
    chk("dateOfBirth", "DOB", old.dateOfBirth, new.dateOfBirth)
    chk("currentClubName", "Club", old.currentClubName, new.currentClubName)
    chk("jobRole", "Job Role", old.jobRole, new.jobRole)
    chk("coachingAttacking", "Attacking", old.coachingAttacking, new.coachingAttacking)
    chk("coachingDefending", "Defending", old.coachingDefending, new.coachingDefending)
    chk("coachingFitness", "Fitness", old.coachingFitness, new.coachingFitness)
    chk("coachingGoalkeeping", "Goalkeeping", old.coachingGoalkeeping, new.coachingGoalkeeping)
    chk("coachingMental", "Mental", old.coachingMental, new.coachingMental)
    chk("coachingTactical", "Tactical", old.coachingTactical, new.coachingTactical)
    chk("coachingTechnical", "Technical", old.coachingTechnical, new.coachingTechnical)
    chk("coachingYoungsters", "Youngsters", old.coachingYoungsters, new.coachingYoungsters)
    chk("mentalDetermination", "Determination", old.mentalDetermination, new.mentalDetermination)
    chk("mentalDiscipline", "Discipline", old.mentalDiscipline, new.mentalDiscipline)
    chk("mentalMotivating", "Motivating", old.mentalMotivating, new.mentalMotivating)
    chk("knowledgeJudgingAbility", "Judging Ability", old.knowledgeJudgingAbility, new.knowledgeJudgingAbility)
    chk("knowledgeJudgingPotential", "Judging Potential", old.knowledgeJudgingPotential, new.knowledgeJudgingPotential)
    chk("knowledgeTactical", "Tactical Knowledge", old.knowledgeTactical, new.knowledgeTactical)
    chk("reputation", "Reputation", old.reputation, new.reputation)
    chk("wagePerWeek", "Weekly Wage", old.wagePerWeek, new.wagePerWeek)
    chk("contractStart", "Contract Start", old.contractStart, new.contractStart)
    chk("contractEnd", "Contract End", old.contractEnd, new.contractEnd)
    return diffs
}
