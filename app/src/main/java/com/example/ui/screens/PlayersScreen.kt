package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.FmvDocument
import com.example.domain.model.PlayerEntity
import com.example.ui.PlayerFilterState
import com.example.ui.components.EmptySaveStateCard
import com.example.ui.components.Formatters
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun PlayersScreen(
    document: FmvDocument?,
    players: List<PlayerEntity>,
    filter: PlayerFilterState,
    onFilterChange: ((PlayerFilterState) -> PlayerFilterState) -> Unit,
    onPlayerClick: (Int) -> Unit,
    onOpenSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (document == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptySaveStateCard(
                title = "No Save Loaded",
                description = "Import an .fmv save file to browse, filter, and edit players.",
                onOpenSaveClick = onOpenSaveClick
            )
        }
        return
    }

    val nationalities = remember(document.players) {
        listOf("All") + document.players.map { it.nationality }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val positions = remember(document.players) {
        listOf("All", "GK", "D", "M", "AM", "ST")
    }
    val clubs = remember(document.players) {
        listOf("All") + document.players.map { it.currentClubName }.filter { it.isNotBlank() }.distinct().sorted()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = { q -> onFilterChange { it.copy(query = q) } },
                placeholder = { Text("Search players by name, ID, or club...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search players") },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onFilterChange { it.copy(query = "") } }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("players_search_input")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                positions.forEach { pos ->
                    FilterChip(
                        selected = filter.position == pos,
                        onClick = { onFilterChange { it.copy(position = pos) } },
                        label = { Text("Pos: $pos") }
                    )
                }
                listOf(0, 12, 15).forEach { minAttr ->
                    FilterChip(
                        selected = filter.minAvgAttribute == minAttr,
                        onClick = { onFilterChange { it.copy(minAvgAttribute = minAttr) } },
                        label = { Text(if (minAttr == 0) "Attr: Any" else "Attr >= $minAttr") }
                    )
                }
            }

            if (nationalities.size > 1 || clubs.size > 1) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    nationalities.take(10).forEach { nat ->
                        FilterChip(
                            selected = filter.nationality == nat,
                            onClick = { onFilterChange { it.copy(nationality = nat) } },
                            label = { Text("Nat: $nat") }
                        )
                    }
                    clubs.take(10).forEach { club ->
                        FilterChip(
                            selected = filter.clubName == club,
                            onClick = { onFilterChange { it.copy(clubName = club) } },
                            label = { Text("Club: $club") }
                        )
                    }
                }
            }

            Text(
                text = "${players.size} player(s) found",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (players.isEmpty()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (document.players.isEmpty()) {
                        "No structured player records were mapped in this .fmv container. Inspect raw strings in Open Save -> Chunk Inspector."
                    } else {
                        "No players match the current search and filter criteria."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(players, key = { it.id }) { player ->
                    PlayerRowCard(
                        player = player,
                        onClick = { onPlayerClick(player.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerRowCard(
    player: PlayerEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("player_card_${player.id}"),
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
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = player.position.ifBlank { "N/A" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = player.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${player.currentClubName.ifBlank { "Free Agent" }} • ${player.nationality} • Age ${player.age}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "ID ${player.id}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = Formatters.formatCurrency(player.transferValue.toLong()),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
