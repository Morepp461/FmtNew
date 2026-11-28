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
import androidx.compose.ui.unit.dp
import com.example.data.FieldEditSpec
import com.example.domain.model.CompetitionEntity
import com.example.domain.model.FmvDocument
import com.example.domain.model.NationEntity
import com.example.ui.components.EmptySaveStateCard
import com.example.ui.components.Formatters
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CompetitionsScreen(
    document: FmvDocument?,
    competitions: List<CompetitionEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    onCompetitionClick: (Int) -> Unit,
    onOpenSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (document == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptySaveStateCard("No Save Loaded", "Import an .fmv save file to browse and edit competitions.", onOpenSaveClick)
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search competitions by name, ID, or nation...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Clear, contentDescription = "Clear") }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("competitions_search_input")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(competitions, key = { it.id }) { comp ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onCompetitionClick(comp.id) }.testTag("comp_card_${comp.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(comp.name, style = MaterialTheme.typography.titleMedium)
                            Text("${comp.nationName} • ${comp.structure} • Rep ${comp.reputation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(Formatters.formatCurrency(comp.prizeMoney), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun CompetitionDetailScreen(
    competition: CompetitionEntity?,
    originalCompetition: CompetitionEntity?,
    onSaveChanges: (CompetitionEntity, List<FieldEditSpec>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (competition == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) { Text("Competition not found.") }
        return
    }
    val baseline = originalCompetition ?: competition
    var isEditMode by remember(competition.id) { mutableStateOf(false) }
    var draft by remember(competition) { mutableStateOf(competition) }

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
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(draft.name, style = MaterialTheme.typography.titleLarge)
                        Text("ID ${draft.id} • ${draft.nationName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!isEditMode) {
                        FilledTonalButton(onClick = { isEditMode = true }) { Icon(Icons.Default.Edit, null); Spacer(Modifier.width(6.dp)); Text("Edit") }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { draft = baseline; isEditMode = false }) { Icon(Icons.Default.Refresh, "Reset") }
                            Button(onClick = {
                                val diffs = listOfNotNull(
                                    diffOrNull("name", "Competition Name", competition.name, draft.name),
                                    diffOrNull("reputation", "Reputation", competition.reputation, draft.reputation),
                                    diffOrNull("nationName", "Nation", competition.nationName, draft.nationName),
                                    diffOrNull("rules", "Rules", competition.rules, draft.rules),
                                    diffOrNull("structure", "Structure", competition.structure, draft.structure),
                                    diffOrNull("prizeMoney", "Prize Money", competition.prizeMoney, draft.prizeMoney),
                                    diffOrNull("competitionInfo", "Info", competition.competitionInfo, draft.competitionInfo)
                                )
                                onSaveChanges(draft, diffs)
                                isEditMode = false
                            }) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(6.dp)); Text("Save") }
                        }
                    }
                }
            }
        }
        item { EditableStringField("Competition Name", draft.name, isEditMode) { draft = draft.copy(name = it) } }
        item { EditableIntField("Reputation", draft.reputation, isEditMode) { draft = draft.copy(reputation = it) } }
        item { EditableStringField("Nation", draft.nationName, isEditMode) { draft = draft.copy(nationName = it) } }
        item { EditableStringField("Structure", draft.structure, isEditMode) { draft = draft.copy(structure = it) } }
        item { EditableStringField("Rules", draft.rules, isEditMode) { draft = draft.copy(rules = it) } }
        item { EditableLongField("Prize Money (£)", draft.prizeMoney, isEditMode) { draft = draft.copy(prizeMoney = it) } }
        item { EditableStringField("Competition Info", draft.competitionInfo, isEditMode) { draft = draft.copy(competitionInfo = it) } }
    }
}

@Composable
fun NationsScreen(
    document: FmvDocument?,
    nations: List<NationEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    onNationClick: (Int) -> Unit,
    onOpenSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (document == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptySaveStateCard("No Save Loaded", "Import an .fmv save file to browse and edit nations.", onOpenSaveClick)
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search nations by name or ID...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Clear, contentDescription = "Clear") }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("nations_search_input")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(nations, key = { it.id }) { nation ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onNationClick(nation.id) }.testTag("nation_card_${nation.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(nation.name, style = MaterialTheme.typography.titleMedium)
                            Text("${nation.continentalInfo} • ${nation.nationality}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("FIFA #${nation.fifaRanking}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.primary)
                            Text("Rep ${nation.reputation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NationDetailScreen(
    nation: NationEntity?,
    originalNation: NationEntity?,
    onSaveChanges: (NationEntity, List<FieldEditSpec>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (nation == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) { Text("Nation not found.") }
        return
    }
    val baseline = originalNation ?: nation
    var isEditMode by remember(nation.id) { mutableStateOf(false) }
    var draft by remember(nation) { mutableStateOf(nation) }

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
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(draft.name, style = MaterialTheme.typography.titleLarge)
                        Text("ID ${draft.id} • FIFA Rank #${draft.fifaRanking}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!isEditMode) {
                        FilledTonalButton(onClick = { isEditMode = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Edit, null); Spacer(Modifier.width(6.dp)); Text("Edit")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { draft = baseline; isEditMode = false }) { Icon(Icons.Default.Refresh, "Reset") }
                            Button(onClick = {
                                val diffs = listOfNotNull(
                                    diffOrNull("name", "Nation Name", nation.name, draft.name),
                                    diffOrNull("nationality", "Nationality", nation.nationality, draft.nationality),
                                    diffOrNull("reputation", "Reputation", nation.reputation, draft.reputation),
                                    diffOrNull("fifaRanking", "FIFA Ranking", nation.fifaRanking, draft.fifaRanking),
                                    diffOrNull("continentalInfo", "Continental Info", nation.continentalInfo, draft.continentalInfo),
                                    diffOrNull("nationRules", "Nation Rules", nation.nationRules, draft.nationRules),
                                    diffOrNull("nationInfo", "Nation Info", nation.nationInfo, draft.nationInfo)
                                )
                                onSaveChanges(draft, diffs)
                                isEditMode = false
                            }) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(6.dp)); Text("Save") }
                        }
                    }
                }
            }
        }
        item { EditableStringField("Nation Name", draft.name, isEditMode) { draft = draft.copy(name = it) } }
        item { EditableStringField("Nationality Adjective", draft.nationality, isEditMode) { draft = draft.copy(nationality = it) } }
        item { EditableIntField("Reputation", draft.reputation, isEditMode) { draft = draft.copy(reputation = it) } }
        item { EditableIntField("FIFA Ranking", draft.fifaRanking, isEditMode) { draft = draft.copy(fifaRanking = it) } }
        item { EditableStringField("Continental Information", draft.continentalInfo, isEditMode) { draft = draft.copy(continentalInfo = it) } }
        item { EditableStringField("Nation Rules", draft.nationRules, isEditMode) { draft = draft.copy(nationRules = it) } }
        item { EditableStringField("Nation Information", draft.nationInfo, isEditMode) { draft = draft.copy(nationInfo = it) } }
    }
}

private fun diffOrNull(key: String, label: String, old: Any, new: Any): FieldEditSpec? {
    return if (old != new) FieldEditSpec(key, label, old.toString(), new.toString()) else null
}
