package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.EditorSettings
import com.example.domain.model.FmvDocument
import com.example.domain.model.SaveComparisonResult
import com.example.ui.components.Formatters
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ThemePreference

@Composable
fun SettingsScreen(
    settings: EditorSettings,
    onThemeChange: (ThemePreference) -> Unit,
    onAutoBackupChange: (Boolean) -> Unit,
    onStrictValidationChange: (Boolean) -> Unit,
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
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = settings.themePreference == pref,
                                onClick = { onThemeChange(pref) },
                                label = { Text(pref.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.testTag("theme_chip_${pref.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Save Integrity & Protection", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatic Backup", style = MaterialTheme.typography.bodyLarge)
                            Text("Snapshot original .fmv bytes before import/export", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.autoBackupEnabled,
                            onCheckedChange = onAutoBackupChange,
                            modifier = Modifier.testTag("switch_auto_backup")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Strict 1–20 Attribute Validation", style = MaterialTheme.typography.bodyLarge)
                            Text("Enforce FM21 Touch attribute bounds before export", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.strictValidationEnabled,
                            onCheckedChange = onStrictValidationChange,
                            modifier = Modifier.testTag("switch_strict_validation")
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Engine & Compatibility Notes", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "• 100% offline processing with zero network permissions.\n" +
                            "• Supports RFC 1950 Zlib multi-stream containers, FMV1 structured containers, GZIP, and raw binary inspection.\n" +
                            "• Detects Zstandard (28 B5 2F FD) frames safely without corrupting unmapped bytes.\n" +
                            "• Every export runs SHA-256 atomic staging + post-write re-parse verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CompareSavesScreen(
    comparison: SaveComparisonResult?,
    modifier: Modifier = Modifier
) {
    if (comparison == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Text(
                text = "No save comparison run yet. Open a primary .fmv save and choose 'Compare .fmv' from Open Save or Dashboard.",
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
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Binary Comparison Summary", style = MaterialTheme.typography.titleMedium)
                    Text("Primary: ${comparison.primaryName} (${Formatters.formatBytes(comparison.primarySize)})", style = MaterialTheme.typography.bodySmall)
                    Text("Secondary: ${comparison.secondaryName} (${Formatters.formatBytes(comparison.secondarySize)})", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = if (comparison.identicalFiles) "Result: Byte-for-byte identical"
                        else "Result: ${comparison.chunkDiffs.size} chunk(s) differ • ${comparison.totalChangedBytes} bytes changed",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (comparison.identicalFiles) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                    )
                    if (comparison.headerDiffOffsets.isNotEmpty()) {
                        Text(
                            text = "Header diff offsets: ${comparison.headerDiffOffsets.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                    }
                }
            }
        }

        items(comparison.chunkDiffs) { diff ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Chunk #${diff.chunkIndex} • ${diff.status}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Changed: ${diff.changedByteCount} B • Size Delta: ${diff.sizeDelta} B • First Diff: ${diff.firstDiffOffset ?: "N/A"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Before: ${diff.beforeHexPreview}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                    Text("After:  ${diff.afterHexPreview}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.tertiary)
                    if (diff.nearbyStrings.isNotEmpty()) {
                        Text("Nearby strings: ${diff.nearbyStrings.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
fun ChunkInspectorScreen(
    document: FmvDocument?,
    stringQuery: String,
    onStringQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (document == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Text("No save loaded to inspect.", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val matchingStrings = remember(document.extractedStrings, stringQuery) {
        val q = stringQuery.trim().lowercase()
        if (q.isEmpty()) document.extractedStrings.take(150)
        else document.extractedStrings.filter { it.text.lowercase().contains(q) }.take(150)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Container Chunks (${document.chunks.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(document.chunks, key = { it.info.index }) { chunk ->
            val info = chunk.info
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Chunk #${info.index} • ${info.compressionType.name} [${info.zlibHeaderHex}]",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (info.memberName != null) {
                        Text(
                            text = info.memberName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Offset: 0x${info.compressedOffset.toString(16).uppercase()} • Compressed: ${info.compressedLength} B → Raw: ${info.uncompressedLength} B",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                    if (info.compressionType == com.example.domain.model.CompressionType.ZSTD) {
                        Text(
                            text = if (info.uncompressedLength > 0) "Zstandard frame: DECOMPRESSED" else "Zstandard frame: DECOMPRESSION FAILED",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (info.uncompressedLength > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = "Adler-32: ${if (info.adlerValid) "VALID" else "MISMATCH"} (0x${info.computedAdler32.toString(16).uppercase()})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (info.adlerValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            Text("Extracted Strings (${document.extractedStrings.size})", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = stringQuery,
                onValueChange = onStringQueryChange,
                placeholder = { Text("Filter extracted payload strings...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (stringQuery.isNotEmpty()) IconButton(onClick = { onStringQueryChange("") }) { Icon(Icons.Default.Clear, "Clear") }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }

        items(matchingStrings) { hit ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(hit.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        text = "C${hit.chunkIndex}@0x${hit.offset.toString(16).uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
