package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.ui.components.AppIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.EditLogEntity
import com.example.data.local.SaveHistoryEntity
import com.example.domain.model.FmvDocument
import com.example.domain.model.PatchOperation
import com.example.ui.components.EmptySaveStateCard
import com.example.ui.components.Formatters
import com.example.ui.components.StatTileCard
import com.example.ui.components.TacticalHeroBanner
import com.example.ui.components.ValidationStatusChip
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DashboardScreen(
    document: FmvDocument?,
    pendingPatches: List<PatchOperation>,
    saveHistory: List<SaveHistoryEntity>,
    editLogs: List<EditLogEntity>,
    onOpenSaveClick: () -> Unit,
    onExportSaveClick: () -> Unit,
    onCompareSavesClick: () -> Unit,
    onOpenChunkInspector: () -> Unit,
    onNavigatePlayers: () -> Unit,
    onNavigateClubs: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TacticalHeroBanner(
                title = document?.metadata?.fileName ?: "FM21 Touch Save Editor",
                subtitle = if (document != null) {
                    "${document.metadata.formatVersionHint} • ${Formatters.formatBytes(document.metadata.fileSizeBytes)}"
                } else {
                    "Offline .fmv binary parser, editor, validator & atomic exporter"
                },
                badgeText = if (document != null) {
                    "ACTIVE SAVE • ${pendingPatches.size} PENDING EDIT(S)"
                } else {
                    "OFFLINE BINARY ENGINE"
                }
            )
        }

        if (document == null) {
            item {
                EmptySaveStateCard(
                    title = "No .fmv Save File Loaded",
                    description = "Open an authentic Football Manager Touch 2021 (.fmv) save file using Android Storage Access Framework. Original files are protected and never overwritten.",
                    onOpenSaveClick = onOpenSaveClick
                )
            }
        } else {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Save File Information", style = MaterialTheme.typography.titleMedium)
                            ValidationStatusChip(document.metadata.validationStatus)
                        }

                        MetaRow("Signature", document.metadata.detectedSignature)
                        MetaRow("Compression", "${document.metadata.compressionType.name} (${document.metadata.totalChunks} chunks)")
                        MetaRow("Payload Size", Formatters.formatBytes(document.metadata.decompressedTotalBytes))
                        MetaRow("SHA-256", document.metadata.sha256.take(24) + "...")
                        MetaRow("Last Modified", Formatters.formatTimestamp(document.metadata.lastModifiedMillis))

                        if (document.metadata.validationMessages.isNotEmpty()) {
                            document.metadata.validationMessages.forEach { msg ->
                                Text(
                                    text = "• $msg",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onExportSaveClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_export_button")
                            ) {
                                Icon(AppIcons.SaveAs, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export New")
                            }
                            FilledTonalButton(
                                onClick = onOpenChunkInspector,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_inspector_button")
                            ) {
                                Icon(AppIcons.DataObject, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Chunks")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenSaveClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_open_another_button")
                            ) {
                                Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Other")
                            }
                            OutlinedButton(
                                onClick = onCompareSavesClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_compare_button")
                            ) {
                                Icon(AppIcons.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Compare")
                            }
                        }
                    }
                }
            }

            item {
                Text("Database Overview", style = MaterialTheme.typography.titleLarge)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTileCard(
                            label = "Total Players",
                            value = document.players.size.toString(),
                            icon = AppIcons.Groups,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_total_players")
                        )
                        StatTileCard(
                            label = "Total Clubs",
                            value = document.clubs.size.toString(),
                            icon = AppIcons.Shield,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_total_clubs")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTileCard(
                            label = "Total Staff",
                            value = document.staff.size.toString(),
                            icon = AppIcons.Badge,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        StatTileCard(
                            label = "Competitions",
                            value = document.competitions.size.toString(),
                            icon = AppIcons.EmojiEvents,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTileCard(
                            label = "Total Nations",
                            value = document.nations.size.toString(),
                            icon = AppIcons.Public,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        StatTileCard(
                            label = "Extracted Strings",
                            value = document.extractedStrings.size.toString(),
                            icon = AppIcons.DataObject,
                            accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (document.players.isNotEmpty() || document.clubs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onNavigatePlayers,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_quick_players")
                        ) {
                            Text("Browse Players")
                        }
                        FilledTonalButton(
                            onClick = onNavigateClubs,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_quick_clubs")
                        ) {
                            Text("Browse Clubs")
                        }
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(AppIcons.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Recent Activities", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (editLogs.isEmpty() && saveHistory.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "No save imports or edits recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }
        } else {
            items(editLogs.take(8)) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${log.entityName} • ${log.fieldLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = Formatters.formatTimestamp(log.timestampMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${log.originalValue} → ${log.newValue} (${log.binaryOffsetDesc})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            items(saveHistory.take(5)) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${item.actionType} • ${Formatters.formatBytes(item.fileSizeBytes)} • ${item.validationStatus}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = item.sha256Prefix,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
