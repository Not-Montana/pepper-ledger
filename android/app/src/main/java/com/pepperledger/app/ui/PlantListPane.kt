package com.pepperledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pepperledger.app.ui.theme.GreenhousePanel
import com.pepperledger.app.ui.theme.GrowEmerald
import com.pepperledger.app.ui.theme.HabaneroContainer
import com.pepperledger.app.ui.theme.HabaneroEmber
import com.pepperledger.app.ui.theme.HairlineBorder
import com.pepperledger.app.ui.theme.InkMuted
import com.pepperledger.app.ui.theme.InkPrimary
import com.pepperledger.app.ui.theme.MossCard
import com.pepperledger.app.ui.theme.MossCardElevated
import uniffi.pepper_ffi.Plant
import uniffi.pepper_ffi.Variety
import java.text.NumberFormat
import java.util.Locale

private val GENERATIONS = listOf("OP", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8")

@Composable
fun PlantListPane(
    plants: List<Plant>,
    varieties: List<Variety> = emptyList(),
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
    onSmartAddClick: () -> Unit = {},
    onAddPlantClick: () -> Unit,
    onLoadDemoClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val varietyMap = varieties.associateBy { it.id }

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = GreenhousePanel,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Plants",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MossCardElevated,
                                border = BorderStroke(1.dp, HairlineBorder),
                            ) {
                                Text(
                                    text = "${plants.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GrowEmerald,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = onSmartAddClick) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "Smart Add (Scan Seed Packet)",
                                    tint = GrowEmerald,
                                )
                            }
                            IconButton(onClick = onScanQrClick) {
                                Icon(
                                    Icons.Default.QrCodeScanner,
                                    contentDescription = "Scan QR",
                                    tint = HabaneroEmber,
                                )
                            }
                            IconButton(onClick = onAddPlantClick) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Add Plant",
                                    tint = GrowEmerald,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search plants, zones, QR…", color = InkMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = InkMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MossCard,
                            unfocusedContainerColor = MossCard,
                            focusedBorderColor = HabaneroEmber,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = InkPrimary,
                            unfocusedTextColor = InkPrimary,
                            cursorColor = HabaneroEmber,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EmberFilterChip(
                            label = "All Gen",
                            selected = generationFilter == null,
                            onClick = { onGenerationFilterChange(null) },
                        )
                        GENERATIONS.forEach { gen ->
                            EmberFilterChip(
                                label = gen,
                                selected = generationFilter == gen,
                                onClick = {
                                    onGenerationFilterChange(if (generationFilter == gen) null else gen)
                                },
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
                            EmberFilterChip(
                                label = "All Zones",
                                selected = zoneFilter == null,
                                onClick = { onZoneFilterChange(null) },
                                useEmerald = true,
                            )
                            availableZones.forEach { zone ->
                                EmberFilterChip(
                                    label = zone,
                                    selected = zoneFilter == zone,
                                    onClick = { onZoneFilterChange(if (zoneFilter == zone) null else zone) },
                                    useEmerald = true,
                                )
                            }
                        }
                    }
                }
            }

            if (plants.isEmpty()) {
                item(key = "empty") {
                    val hasFilters = searchQuery.isNotBlank() || generationFilter != null || zoneFilter != null
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MossCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = HabaneroEmber,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = if (hasFilters) "No matching plants" else "Your ledger is empty",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                            )
                            Text(
                                text = if (hasFilters) {
                                    "Try clearing your search or filters."
                                } else {
                                    "Add your first pepper manually, scan a seed pouch with Gemini, or load sample plants to explore."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                            )
                            if (!hasFilters) {
                                Button(
                                    onClick = onSmartAddClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Smart Add (Scan Packet)")
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = onAddPlantClick,
                                        border = BorderStroke(1.dp, GrowEmerald.copy(alpha = 0.7f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GrowEmerald),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Add Plant")
                                    }
                                    OutlinedButton(
                                        onClick = onLoadDemoClick,
                                        border = BorderStroke(1.dp, HairlineBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = InkMuted),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Load Demo")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(plants, key = { it.id }) { plant ->
                val selected = plant.id == selectedPlantId
                val variety = plant.varietyId?.let { varietyMap[it] }
                val shuText = formatShuBadge(variety)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPlant(plant.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MossCardElevated else MossCard,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) HabaneroEmber else HairlineBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = plant.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (variety != null) {
                                    Text(
                                        text = variety.species.ifBlank { variety.name },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) HabaneroContainer else Color(0xFF232E2A),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) HabaneroEmber.copy(alpha = 0.6f) else HairlineBorder,
                                ),
                            ) {
                                Text(
                                    text = plant.generation,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) HabaneroEmber else InkPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (shuText != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = HabaneroContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Default.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = HabaneroEmber,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = shuText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFFB599),
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF222D28),
                            ) {
                                Text(
                                    text = plant.locationZone,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(GrowEmerald),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${plant.status}  •  ${plant.potSize}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted,
                                )
                            }
                            Text(
                                text = plant.qrSlug,
                                style = MaterialTheme.typography.labelSmall,
                                color = GrowEmerald.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmberFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    useEmerald: Boolean = false,
) {
    val activeColor = if (useEmerald) GrowEmerald else HabaneroEmber
    val activeTextColor = if (useEmerald) Color(0xFF062016) else Color.White

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        },
        shape = RoundedCornerShape(10.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MossCard,
            labelColor = InkMuted,
            selectedContainerColor = activeColor,
            selectedLabelColor = activeTextColor,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = HairlineBorder,
            selectedBorderColor = activeColor,
        ),
    )
}

private fun formatShuBadge(variety: Variety?): String? {
    val shu = variety?.heatShuMax ?: variety?.heatShuMin ?: return null
    val formatted = NumberFormat.getIntegerInstance(Locale.US).format(shu)
    return "$formatted SHU"
}
