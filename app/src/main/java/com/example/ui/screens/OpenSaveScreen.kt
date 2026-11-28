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
import androidx.compose.material3.IconButton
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
import com.example.data.BackupEntry
import com.example.data.local.EditLogEntity
import com.example.domain.model.FmvDocument
import com.example.domain.model.PatchOperation
import com.example.ui.components.Formatters
import com.example.ui.components.ValidationStatusChip
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun OpenSaveScreen(
    document: FmvDocument?,
    pendingPatches: List<PatchOperation>,
    backups: List<BackupEntry>,
    editLogs: List<EditLogEntity>,
    onPickSaveFile: () -> Unit,
    onPickCompareFile: () -> Unit,
    onExportNewSave: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: (BackupEntry) -> Unit,
    onDeleteBackup: (BackupEntry) -> Unit,
    onOpenChunkInspector: () -> Unit,
    onOpenCompareResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(AppIcons.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("File Manager & Save Protection", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Opens .fmv files via Android Storage Access Framework (SAF). Original files are read-only and never overwritten automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onPickSaveFile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("saf_open_fmv_button")
                    ) {
                        Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import .fmv Save File")
                    }

                    if (document != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onExportNewSave,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("saf_export_fmv_button")
                            ) {
                                Icon(AppIcons.SaveAs, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export (${pendingPatches.size})")
                            }
                            OutlinedButton(
                                onClick = onCreateBackup,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("manual_backup_button")
                            ) {
                                Icon(AppIcons.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Backup Now")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPickCompareFile,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("compare_fmv_button")
                            ) {
                                Icon(AppIcons.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Compare .fmv")
                            }
                            OutlinedButton(
                                onClick = onOpenChunkInspector,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("chunk_inspector_button")
                            ) {
                                Icon(AppIcons.DataObject, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Chunk Inspector")
                            }
                        }
                    }
                }
            }
        }

        if (document != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Binary Header & Integrity", style = MaterialTheme.typography.titleMedium)
                            ValidationStatusChip(document.metadata.validationStatus)
                        }
                        Text(
                            text = "Magic: ${document.metadata.magicHex}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                        Text(
                            text = "Header ASCII: ${document.metadata.headerAsciiPreview.ifBlank { "(binary)" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "SHA-256: ${document.metadata.sha256}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedButton(
                            onClick = onOpenCompareResults,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("View Last Comparison Report")
                        }
                    }
                }
            }
        }

        item {
            Text("Automatic & Manual Backups (${backups.size})", style = MaterialTheme.typography.titleLarge)
        }

        if (backups.isEmpty()) {
            item {
                Text(
                    text = "No local backups saved yet. Opening or exporting a save automatically snapshots the original file.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(backups, key = { it.absolutePath }) { backup ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = backup.fileName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.formatBytes(backup.sizeBytes)} • SHA ${backup.sha256Prefix} • ${Formatters.formatTimestamp(backup.createdAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onRestoreBackup(backup) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(AppIcons.Restore, contentDescription = "Restore backup", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { onDeleteBackup(backup) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(AppIcons.DeleteOutline, contentDescription = "Delete backup", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            Text("Modification History (${editLogs.size})", style = MaterialTheme.typography.titleLarge)
        }

        items(editLogs.take(20)) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("${log.entityCategory} • ${log.entityName}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${log.fieldLabel}: ${log.originalValue} → ${log.newValue}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "${log.saveFileName} • ${log.binaryOffsetDesc}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
