package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FieldEditSpec
import com.example.domain.model.PlayerEntity
import com.example.ui.components.AttributeEditorRow
import com.example.ui.components.Formatters

@Composable
fun PlayerDetailScreen(
    player: PlayerEntity?,
    originalPlayer: PlayerEntity?,
    strictValidation: Boolean,
    onSaveChanges: (PlayerEntity, List<FieldEditSpec>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (player == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Text("Player not found in current save.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val baseline = originalPlayer ?: player
    var isEditMode by remember(player.id) { mutableStateOf(false) }
    var draft by remember(player) { mutableStateOf(player) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Attributes", "Contract", "History", "Hidden")

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Edit/Save bar
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(draft.fullName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "ID ${draft.id} • ${draft.position} • ${draft.currentClubName.ifBlank { "Free Agent" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isEditMode) {
                    FilledTonalButton(
                        onClick = { isEditMode = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_edit_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                draft = baseline
                                isEditMode = false
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset")
                        }
                        Button(
                            onClick = {
                                val diffs = computePlayerDiffs(player, draft)
                                onSaveChanges(draft, diffs)
                                isEditMode = false
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_save_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) },
                    modifier = Modifier.testTag("player_tab_${title.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item { Text("Identity", style = MaterialTheme.typography.titleMedium) }
                    item { EditableStringField("First Name", draft.firstName, isEditMode) { draft = draft.copy(firstName = it, fullName = "$it ${draft.lastName}".trim()) } }
                    item { EditableStringField("Last Name", draft.lastName, isEditMode) { draft = draft.copy(lastName = it, fullName = "${draft.firstName} $it".trim()) } }
                    item { EditableStringField("Common Name", draft.commonName, isEditMode) { draft = draft.copy(commonName = it) } }
                    item { EditableStringField("Date of Birth", draft.dateOfBirth, isEditMode) { draft = draft.copy(dateOfBirth = it) } }
                    item { EditableIntField("Age", draft.age, isEditMode) { draft = draft.copy(age = it) } }
                    item { EditableStringField("Nationality", draft.nationality, isEditMode) { draft = draft.copy(nationality = it) } }
                    item { EditableStringField("Second Nationality", draft.secondNationality, isEditMode) { draft = draft.copy(secondNationality = it) } }
                    item { EditableStringField("Place of Birth", draft.placeOfBirth, isEditMode) { draft = draft.copy(placeOfBirth = it) } }
                    item { EditableIntField("Height (cm)", draft.heightCm, isEditMode) { draft = draft.copy(heightCm = it) } }
                    item { EditableIntField("Weight (kg)", draft.weightKg, isEditMode) { draft = draft.copy(weightKg = it) } }
                    item { EditableStringField("Preferred Foot", draft.preferredFoot, isEditMode) { draft = draft.copy(preferredFoot = it) } }
                    item { Text("Career Snapshot", style = MaterialTheme.typography.titleMedium) }
                    item { EditableStringField("Position", draft.position, isEditMode) { draft = draft.copy(position = it) } }
                    item { EditableStringField("Preferred Position", draft.preferredPosition, isEditMode) { draft = draft.copy(preferredPosition = it) } }
                    item { EditableIntField("Reputation", draft.reputation, isEditMode) { draft = draft.copy(reputation = it) } }
                }

                1 -> {
                    item { Text("Technical Attributes (1–20)", style = MaterialTheme.typography.titleMedium) }
                    val techFields = listOf(
                        Triple("Corners", baseline.technical.corners, draft.technical.corners) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(corners = v)) },
                        Triple("Crossing", baseline.technical.crossing, draft.technical.crossing) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(crossing = v)) },
                        Triple("Dribbling", baseline.technical.dribbling, draft.technical.dribbling) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(dribbling = v)) },
                        Triple("Finishing", baseline.technical.finishing, draft.technical.finishing) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(finishing = v)) },
                        Triple("First Touch", baseline.technical.firstTouch, draft.technical.firstTouch) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(firstTouch = v)) },
                        Triple("Free Kick Taking", baseline.technical.freeKickTaking, draft.technical.freeKickTaking) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(freeKickTaking = v)) },
                        Triple("Heading", baseline.technical.heading, draft.technical.heading) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(heading = v)) },
                        Triple("Long Shots", baseline.technical.longShots, draft.technical.longShots) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(longShots = v)) },
                        Triple("Long Throws", baseline.technical.longThrows, draft.technical.longThrows) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(longThrows = v)) },
                        Triple("Marking", baseline.technical.marking, draft.technical.marking) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(marking = v)) },
                        Triple("Passing", baseline.technical.passing, draft.technical.passing) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(passing = v)) },
                        Triple("Penalty Taking", baseline.technical.penaltyTaking, draft.technical.penaltyTaking) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(penaltyTaking = v)) },
                        Triple("Tackling", baseline.technical.tackling, draft.technical.tackling) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(tackling = v)) },
                        Triple("Technique", baseline.technical.technique, draft.technical.technique) to { v: Int -> draft = draft.copy(technical = draft.technical.copy(technique = v)) }
                    )
                    items(techFields.size) { idx ->
                        val (triple, setter) = techFields[idx]
                        AttributeEditorRow(
                            label = triple.first,
                            originalValue = triple.second,
                            currentValue = triple.third,
                            isEditable = isEditMode,
                            strictValidation = strictValidation,
                            onValueChange = setter,
                            onReset = { setter(triple.second) }
                        )
                    }

                    item { Text("Mental Attributes (1–20)", style = MaterialTheme.typography.titleMedium) }
                    val mentalFields = listOf(
                        Triple("Aggression", baseline.mental.aggression, draft.mental.aggression) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(aggression = v)) },
                        Triple("Anticipation", baseline.mental.anticipation, draft.mental.anticipation) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(anticipation = v)) },
                        Triple("Bravery", baseline.mental.bravery, draft.mental.bravery) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(bravery = v)) },
                        Triple("Composure", baseline.mental.composure, draft.mental.composure) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(composure = v)) },
                        Triple("Concentration", baseline.mental.concentration, draft.mental.concentration) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(concentration = v)) },
                        Triple("Decisions", baseline.mental.decisions, draft.mental.decisions) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(decisions = v)) },
                        Triple("Determination", baseline.mental.determination, draft.mental.determination) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(determination = v)) },
                        Triple("Flair", baseline.mental.flair, draft.mental.flair) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(flair = v)) },
                        Triple("Leadership", baseline.mental.leadership, draft.mental.leadership) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(leadership = v)) },
                        Triple("Off The Ball", baseline.mental.offTheBall, draft.mental.offTheBall) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(offTheBall = v)) },
                        Triple("Positioning", baseline.mental.positioning, draft.mental.positioning) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(positioning = v)) },
                        Triple("Teamwork", baseline.mental.teamwork, draft.mental.teamwork) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(teamwork = v)) },
                        Triple("Vision", baseline.mental.vision, draft.mental.vision) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(vision = v)) },
                        Triple("Work Rate", baseline.mental.workRate, draft.mental.workRate) to { v: Int -> draft = draft.copy(mental = draft.mental.copy(workRate = v)) }
                    )
                    items(mentalFields.size) { idx ->
                        val (triple, setter) = mentalFields[idx]
                        AttributeEditorRow(
                            label = triple.first,
                            originalValue = triple.second,
                            currentValue = triple.third,
                            isEditable = isEditMode,
                            strictValidation = strictValidation,
                            onValueChange = setter,
                            onReset = { setter(triple.second) }
                        )
                    }

                    item { Text("Physical Attributes (1–20)", style = MaterialTheme.typography.titleMedium) }
                    val physFields = listOf(
                        Triple("Acceleration", baseline.physical.acceleration, draft.physical.acceleration) to { v: Int -> draft = draft.copy(physical = draft.physical.copy(acceleration = v)) },
                        Triple("Agility", baseline.physical.agility, draft.physical.agility) to { v: Int -> draft = draft.copy(physical = draft.physical.copy(agility = v)) },
                        Triple("Balance", baseline.physical.balance, draft.physical.balance) to { v: Int -> draft = draft.copy(physical = draft.physical.copy(balance = v)) },
                        Triple("Jumping Reach", baseline.physical.jumpingReach, draft.physical.jumpingReach) to { v: Int -> draft = draft.copy(physical = draft.physical.copy(jumpingReach = v)) },
                        Triple("Natural Fitness", baseline.physical.naturalFitness, draft.physical.naturalFitness) to { v: Int -> draft = draft.copy(physical = draft.physical.copy(naturalFitness = v)) },
                        Triple("Pace", baseline.physical.pace, draft.physical.pace) to { v: Int -> draft = draft.copy(physical = draft.physical.copy(pace = v)) },
                        Triple("Stamina", baseline.physical.stamina, draft.physical.stamina) to { v: Int -> draft = draft.copy(physical = draft.physical.copy(stamina = v)) },
                        Triple("Strength", baseline.physical.strength, draft.physical.strength) to { v: Int -> draft = draft.copy(physical = draft.physical.copy(strength = v)) }
                    )
                    items(physFields.size) { idx ->
                        val (triple, setter) = physFields[idx]
                        AttributeEditorRow(
                            label = triple.first,
                            originalValue = triple.second,
                            currentValue = triple.third,
                            isEditable = isEditMode,
                            strictValidation = strictValidation,
                            onValueChange = setter,
                            onReset = { setter(triple.second) }
                        )
                    }
                }

                2 -> {
                    item { Text("Contract & Valuation", style = MaterialTheme.typography.titleMedium) }
                    item { EditableStringField("Current Club", draft.currentClubName, isEditMode) { draft = draft.copy(currentClubName = it) } }
                    item { EditableStringField("Squad Status", draft.squadStatus, isEditMode) { draft = draft.copy(squadStatus = it) } }
                    item { EditableStringField("Contract Start", draft.contractStart, isEditMode) { draft = draft.copy(contractStart = it) } }
                    item { EditableStringField("Contract End", draft.contractEnd, isEditMode) { draft = draft.copy(contractEnd = it) } }
                    item { EditableIntField("Weekly Wage (£)", draft.wagePerWeek, isEditMode) { draft = draft.copy(wagePerWeek = it) } }
                    item { EditableIntField("Appearance Bonus (£)", draft.bonusPerAppearance, isEditMode) { draft = draft.copy(bonusPerAppearance = it) } }
                    item { EditableIntField("Release Clause (£)", draft.releaseClause, isEditMode) { draft = draft.copy(releaseClause = it) } }
                    item { EditableIntField("Transfer Value (£)", draft.transferValue, isEditMode) { draft = draft.copy(transferValue = it) } }
                    item { EditableStringField("Transfer Status", draft.transferStatus, isEditMode) { draft = draft.copy(transferStatus = it) } }
                }

                3 -> {
                    item { Text("International & Career History", style = MaterialTheme.typography.titleMedium) }
                    item { EditableIntField("International Caps", draft.internationalCaps, isEditMode) { draft = draft.copy(internationalCaps = it) } }
                    item { EditableIntField("International Goals", draft.internationalGoals, isEditMode) { draft = draft.copy(internationalGoals = it) } }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Career Summary", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Club: ${draft.currentClubName} (ID ${draft.currentClubId})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Valuation: ${Formatters.formatCurrency(draft.transferValue.toLong())} • Wage: ${Formatters.formatCurrency(draft.wagePerWeek.toLong())}/wk",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = draft.historySummary.ifBlank { "No extra history blocks decoded." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                4 -> {
                    item { Text("Hidden Attributes (1–20)", style = MaterialTheme.typography.titleMedium) }
                    val hiddenFields = listOf(
                        Triple("Adaptability", baseline.hidden.adaptability, draft.hidden.adaptability) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(adaptability = v)) },
                        Triple("Ambition", baseline.hidden.ambition, draft.hidden.ambition) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(ambition = v)) },
                        Triple("Consistency", baseline.hidden.consistency, draft.hidden.consistency) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(consistency = v)) },
                        Triple("Dirtiness", baseline.hidden.dirtiness, draft.hidden.dirtiness) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(dirtiness = v)) },
                        Triple("Important Matches", baseline.hidden.importantMatches, draft.hidden.importantMatches) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(importantMatches = v)) },
                        Triple("Injury Proneness", baseline.hidden.injuryProneness, draft.hidden.injuryProneness) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(injuryProneness = v)) },
                        Triple("Loyalty", baseline.hidden.loyalty, draft.hidden.loyalty) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(loyalty = v)) },
                        Triple("Pressure", baseline.hidden.pressure, draft.hidden.pressure) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(pressure = v)) },
                        Triple("Professionalism", baseline.hidden.professionalism, draft.hidden.professionalism) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(professionalism = v)) },
                        Triple("Sportsmanship", baseline.hidden.sportsmanship, draft.hidden.sportsmanship) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(sportsmanship = v)) },
                        Triple("Temperament", baseline.hidden.temperament, draft.hidden.temperament) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(temperament = v)) },
                        Triple("Versatility", baseline.hidden.versatility, draft.hidden.versatility) to { v: Int -> draft = draft.copy(hidden = draft.hidden.copy(versatility = v)) }
                    )
                    items(hiddenFields.size) { idx ->
                        val (triple, setter) = hiddenFields[idx]
                        AttributeEditorRow(
                            label = triple.first,
                            originalValue = triple.second,
                            currentValue = triple.third,
                            isEditable = isEditMode,
                            strictValidation = strictValidation,
                            onValueChange = setter,
                            onReset = { setter(triple.second) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditableStringField(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun EditableIntField(
    label: String,
    value: Int,
    enabled: Boolean,
    onValueChange: (Int) -> Unit
) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { raw ->
            val cleaned = raw.filter { it.isDigit() || it == '-' }
            cleaned.toIntOrNull()?.let(onValueChange)
        },
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun EditableLongField(
    label: String,
    value: Long,
    enabled: Boolean,
    onValueChange: (Long) -> Unit
) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { raw ->
            val cleaned = raw.filter { it.isDigit() || it == '-' }
            cleaned.toLongOrNull()?.let(onValueChange)
        },
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

private fun computePlayerDiffs(old: PlayerEntity, new: PlayerEntity): List<FieldEditSpec> {
    val diffs = mutableListOf<FieldEditSpec>()
    fun chk(key: String, label: String, a: Any, b: Any) {
        if (a != b) diffs.add(FieldEditSpec(key, label, a.toString(), b.toString()))
    }
    chk("firstName", "First Name", old.firstName, new.firstName)
    chk("lastName", "Last Name", old.lastName, new.lastName)
    chk("commonName", "Common Name", old.commonName, new.commonName)
    chk("dateOfBirth", "Date of Birth", old.dateOfBirth, new.dateOfBirth)
    chk("age", "Age", old.age, new.age)
    chk("nationality", "Nationality", old.nationality, new.nationality)
    chk("secondNationality", "Second Nationality", old.secondNationality, new.secondNationality)
    chk("placeOfBirth", "Place of Birth", old.placeOfBirth, new.placeOfBirth)
    chk("heightCm", "Height (cm)", old.heightCm, new.heightCm)
    chk("weightKg", "Weight (kg)", old.weightKg, new.weightKg)
    chk("preferredFoot", "Preferred Foot", old.preferredFoot, new.preferredFoot)
    chk("currentClubName", "Current Club", old.currentClubName, new.currentClubName)
    chk("squadStatus", "Squad Status", old.squadStatus, new.squadStatus)
    chk("position", "Position", old.position, new.position)
    chk("preferredPosition", "Preferred Position", old.preferredPosition, new.preferredPosition)
    chk("contractStart", "Contract Start", old.contractStart, new.contractStart)
    chk("contractEnd", "Contract End", old.contractEnd, new.contractEnd)
    chk("wagePerWeek", "Weekly Wage", old.wagePerWeek, new.wagePerWeek)
    chk("bonusPerAppearance", "Appearance Bonus", old.bonusPerAppearance, new.bonusPerAppearance)
    chk("releaseClause", "Release Clause", old.releaseClause, new.releaseClause)
    chk("transferValue", "Transfer Value", old.transferValue, new.transferValue)
    chk("transferStatus", "Transfer Status", old.transferStatus, new.transferStatus)
    chk("reputation", "Reputation", old.reputation, new.reputation)
    chk("internationalCaps", "International Caps", old.internationalCaps, new.internationalCaps)
    chk("internationalGoals", "International Goals", old.internationalGoals, new.internationalGoals)

    old.technical.asMap().zip(new.technical.asMap()).forEach { (a, b) -> chk("tech_${a.first}", a.first, a.second, b.second) }
    old.mental.asMap().zip(new.mental.asMap()).forEach { (a, b) -> chk("men_${a.first}", a.first, a.second, b.second) }
    old.physical.asMap().zip(new.physical.asMap()).forEach { (a, b) -> chk("phy_${a.first}", a.first, a.second, b.second) }
    old.hidden.asMap().zip(new.hidden.asMap()).forEach { (a, b) -> chk("hid_${a.first}", a.first, a.second, b.second) }

    return diffs
}
