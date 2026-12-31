package com.pepperledger.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uniffi.pepper_ffi.Plant

private val GENERATIONS = listOf("OP", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8")

@Composable
fun PlantListPane(
    plants: List<Plant>,
    selectedPlantId: Long?,
    searchQuery: String,
    generationFilter: String?,
    zoneFilter: String?,
    availableZones: List<String>,
    onSearchChange: (String) -> Unit,
    onGenerationFilterChange: (String?) -> Unit,
    onZoneFilterChange: (String?) -> Unit,
    onSelectPlant: (Long) -> Unit,
    onScanQrClick: () -> Unit,
    onAddPlantClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        tonalElevation = 1.dp,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header") {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Plants (${plants.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Row {
                            IconButton(onClick = onScanQrClick) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR")
                            }
                            IconButton(onClick = onAddPlantClick) {
                                Icon(Icons.Default.Add, contentDescription = "Add Plant")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search label, zone, QR…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = generationFilter == null,
                            onClick = { onGenerationFilterChange(null) },
                            label = { Text("All Gen") },
                        )
                        GENERATIONS.forEach { gen ->
                            FilterChip(
                                selected = generationFilter == gen,
                                onClick = {
                                    onGenerationFilterChange(if (generationFilter == gen) null else gen)
                                },
                                label = { Text(gen) },
                            )
                        }
                    }

                    if (availableZones.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = zoneFilter == null,
                                onClick = { onZoneFilterChange(null) },
                                label = { Text("All Zones") },
                            )
                            availableZones.forEach { zone ->
                                FilterChip(
                                    selected = zoneFilter == zone,
                                    onClick = { onZoneFilterChange(if (zoneFilter == zone) null else zone) },
                                    label = { Text(zone) },
                                )
                            }
                        }
                    }
                }
            }

            items(plants, key = { it.id }) { plant ->
                val selected = plant.id == selectedPlantId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPlant(plant.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (selected) 3.dp else 1.dp,
                    ),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = plant.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            SuggestionChip(
                                onClick = { onSelectPlant(plant.id) },
                                label = { Text(plant.generation) },
                            )
                        }
                        Text(
                            text = "${plant.locationZone}  •  ${plant.potSize}  •  ${plant.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "QR: ${plant.qrSlug}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }
}
