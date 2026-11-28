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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import com.example.ui.components.AppIcons
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.FieldEditSpec
import com.example.domain.model.ClubEntity
import com.example.domain.model.FmvDocument
import com.example.domain.model.PlayerEntity
import com.example.ui.components.EmptySaveStateCard
import com.example.ui.components.Formatters
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransfersScreen(
    document: FmvDocument?,
    onExecuteTransfer: (PlayerEntity, ClubEntity?, Int, String, String) -> Unit,
    onOpenSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (document == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptySaveStateCard("No Save Loaded", "Import an .fmv save file to manage player transfers and free agent releases.", onOpenSaveClick)
        }
        return
    }

    var selectedPlayer by remember(document.players) { mutableStateOf(document.players.firstOrNull()) }
    var selectedClub by remember(document.clubs) { mutableStateOf<ClubEntity?>(document.clubs.firstOrNull()) }
    var playerMenuExpanded by remember { mutableStateOf(false) }
    var clubMenuExpanded by remember { mutableStateOf(false) }
    var transferValue by remember(selectedPlayer) { mutableIntStateOf(selectedPlayer?.transferValue ?: 0) }
    var transferStatus by remember(selectedPlayer) { mutableStateOf(selectedPlayer?.transferStatus ?: "None") }
    var transferDate by remember { mutableStateOf("2021-01-01") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(AppIcons.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Transfer / Club Assignment", style = MaterialTheme.typography.titleMedium)
                    }

                    if (document.players.isEmpty()) {
                        Text(
                            text = "No structured player records available in the active save.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = playerMenuExpanded,
                            onExpandedChange = { playerMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedPlayer?.let { "${it.fullName} (${it.currentClubName})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select Player") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = playerMenuExpanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = playerMenuExpanded,
                                onDismissRequest = { playerMenuExpanded = false }
                            ) {
                                document.players.take(50).forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text("${p.fullName} • ${p.currentClubName}") },
                                        onClick = {
                                            selectedPlayer = p
                                            transferValue = p.transferValue
                                            transferStatus = p.transferStatus
                                            playerMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = clubMenuExpanded,
                            onExpandedChange = { clubMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedClub?.name ?: "Free Agent (Unattached)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Destination Club") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clubMenuExpanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = clubMenuExpanded,
                                onDismissRequest = { clubMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Free Agent (Unattached)") },
                                    onClick = {
                                        selectedClub = null
                                        clubMenuExpanded = false
                                    }
                                )
                                document.clubs.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text("${c.name} (${c.nationName})") },
                                        onClick = {
                                            selectedClub = c
                                            clubMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        EditableIntField("Transfer Value (£)", transferValue, true) { transferValue = it }
                        EditableStringField("Transfer Status (e.g. Listed, Loan, None)", transferStatus, true) { transferStatus = it }
                        EditableStringField("Transfer Date", transferDate, true) { transferDate = it }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    selectedPlayer?.let { p ->
                                        onExecuteTransfer(p, selectedClub, transferValue, transferStatus, transferDate)
                                    }
                                },
                                enabled = selectedPlayer != null,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("execute_transfer_button")
                            ) {
                                Text("Confirm Transfer")
                            }
                            OutlinedButton(
                                onClick = {
                                    selectedPlayer?.let { p ->
                                        onExecuteTransfer(p, null, 0, "Free Agent", transferDate)
                                    }
                                },
                                enabled = selectedPlayer != null,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("release_free_agent_button")
                            ) {
                                Text("Free Agent")
                            }
                        }
                    }
                }
            }
        }

        item { Text("Transfer History (${document.transfers.size})", style = MaterialTheme.typography.titleLarge) }

        if (document.transfers.isEmpty()) {
            item {
                Text(
                    text = "No transfer history records present in this save.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(document.transfers, key = { it.id }) { t ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.playerName, style = MaterialTheme.typography.titleSmall)
                            Text(Formatters.formatCurrency(t.transferValue.toLong()), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${t.fromClubName} → ${t.toClubName} (${t.transferStatus})", style = MaterialTheme.typography.bodySmall)
                        Text("Date: ${t.transferDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun FinanceScreen(
    document: FmvDocument?,
    onSaveClubFinance: (ClubEntity, List<FieldEditSpec>) -> Unit,
    onOpenSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (document == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptySaveStateCard("No Save Loaded", "Import an .fmv save file to inspect and edit club finances, budgets, and wage bills.", onOpenSaveClick)
        }
        return
    }

    if (document.clubs.isEmpty()) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Text(
                text = "No structured club finance records decoded from this save.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(document.clubs, key = { it.id }) { club ->
            val playerWageSum = remember(document.players, club.id) {
                document.players.filter { it.currentClubId == club.id }.sumOf { it.wagePerWeek.toLong() }
            }
            val staffWageSum = remember(document.staff, club.id) {
                document.staff.filter { it.currentClubId == club.id }.sumOf { it.wagePerWeek.toLong() }
            }

            var balance by remember(club) { mutableStateOf(club.balance) }
            var transferBudget by remember(club) { mutableStateOf(club.transferBudget) }
            var wageBudget by remember(club) { mutableStateOf(club.wageBudget) }
            val hasChanges = balance != club.balance || transferBudget != club.transferBudget || wageBudget != club.wageBudget

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, if (hasChanges) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(AppIcons.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(club.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Player Wages: ${Formatters.formatCurrency(playerWageSum)}/wk • Staff Wages: ${Formatters.formatCurrency(staffWageSum)}/wk",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    EditableLongField("Club Balance (£)", balance, true) { balance = it }
                    EditableLongField("Transfer Budget (£)", transferBudget, true) { transferBudget = it }
                    EditableLongField("Wage Budget (£/wk)", wageBudget, true) { wageBudget = it }

                    if (hasChanges) {
                        Button(
                            onClick = {
                                val updated = club.copy(balance = balance, transferBudget = transferBudget, wageBudget = wageBudget)
                                val diffs = buildList {
                                    if (club.balance != balance) add(FieldEditSpec("balance", "Club Balance", club.balance.toString(), balance.toString()))
                                    if (club.transferBudget != transferBudget) add(FieldEditSpec("transferBudget", "Transfer Budget", club.transferBudget.toString(), transferBudget.toString()))
                                    if (club.wageBudget != wageBudget) add(FieldEditSpec("wageBudget", "Wage Budget", club.wageBudget.toString(), wageBudget.toString()))
                                }
                                onSaveClubFinance(updated, diffs)
                            },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_finance_club_${club.id}")
                        ) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Apply Financial Changes")
                        }
                    }
                }
            }
        }
    }
}
