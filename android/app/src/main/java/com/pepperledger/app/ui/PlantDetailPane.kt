package com.pepperledger.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import uniffi.pepper_ffi.CareAndEnvironmentLog
import uniffi.pepper_ffi.CrossEvent
import uniffi.pepper_ffi.GerminationBatch
import uniffi.pepper_ffi.HarvestAndSauceBatch
import uniffi.pepper_ffi.Plant
import uniffi.pepper_ffi.PodPhenotype
import uniffi.pepper_ffi.SeedLot
import uniffi.pepper_ffi.Variety
import java.io.File

@Composable
fun PlantDetailPane(
    state: PepperUiState,
    isCompact: Boolean = false,
    onSelectTab: (DetailTab) -> Unit,
    onOpenPodCamera: (Long) -> Unit,
    onAddPhenotypeClick: (Long) -> Unit,
    onAddCareClick: (Long) -> Unit,
    onAddSeedLotClick: (Long) -> Unit,
    onAddHarvestClick: (Long) -> Unit,
    onAddCrossClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val plant = state.selectedPlant
    if (plant == null) {
        Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Select a plant or scan a QR tag to view details.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val variety = plant.varietyId?.let { vid -> state.varieties.firstOrNull { it.id == vid } }
    val cross = plant.crossEventId?.let { cid -> state.crossEvents.firstOrNull { it.id == cid } }

    Column(modifier = modifier.fillMaxSize()) {
        // Header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 14.dp else 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${plant.label}  (${plant.generation})",
                    style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${plant.locationZone} • ${plant.potSize} • QR ${plant.qrSlug} • Planted ${plant.plantedDate}",
                    style = if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = { onOpenPodCamera(plant.id) }) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                if (!isCompact) {
                    Spacer(Modifier.size(6.dp))
                    Text("Pod Photo")
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = state.selectedTab.ordinal, edgePadding = if (isCompact) 8.dp else 52.dp) {
            DetailTab.entries.forEach { tab ->
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.title, maxLines = 1) },
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            when (state.selectedTab) {
                DetailTab.OVERVIEW -> OverviewTab(
                    plant = plant,
                    variety = variety,
                    cross = cross,
                    allCrosses = state.crossEvents,
                    onAddCrossClick = onAddCrossClick,
                )
                DetailTab.PHENOTYPES -> PhenotypesTab(
                    plantId = plant.id,
                    phenotypes = state.podPhenotypes,
                    onAddPhenotypeClick = onAddPhenotypeClick,
                    onOpenPodCamera = onOpenPodCamera,
                )
                DetailTab.SEEDS -> SeedsTab(
                    plantId = plant.id,
                    seedLots = state.seedLots,
                    germinationBatches = state.germinationBatches,
                    onAddSeedLotClick = onAddSeedLotClick,
                )
                DetailTab.CARE -> CareTab(
                    plantId = plant.id,
                    logs = state.careLogs,
                    onAddCareClick = onAddCareClick,
                )
                DetailTab.HARVEST -> HarvestTab(
                    plantId = plant.id,
                    batches = state.harvestBatches,
                    onAddHarvestClick = onAddHarvestClick,
                )
            }
        }
    }
}

@Composable
private fun OverviewTab(
    plant: Plant,
    variety: Variety?,
    cross: CrossEvent?,
    allCrosses: List<CrossEvent>,
    onAddCrossClick: () -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            InfoCard("Plant Record") {
                Text("Status: ${plant.status}")
                Text("Pot size: ${plant.potSize}")
                Text("Zone: ${plant.locationZone}")
                Text("Generation: ${plant.generation}")
                Text("QR Slug: ${plant.qrSlug}")
                if (plant.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Notes: ${plant.notes}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (variety != null) {
            item {
                InfoCard("Variety: ${variety.name}") {
                    Text("Species: ${variety.species}")
                    Text("Origin: ${variety.origin}")
                    Text("Heat (SHU): ${variety.heatShuMin ?: "?"} – ${variety.heatShuMax ?: "?"}")
                    Text("Days to maturity: ${variety.daysToMaturity ?: "?"}")
                    if (variety.description.isNotBlank()) Text(variety.description)
                }
            }
        }
        item {
            InfoCard(
                title = if (cross != null) "Parentage Cross: ${cross.code}" else "Cross Events (F1–F8)",
                action = {
                    OutlinedButton(onClick = onAddCrossClick) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("Log Cross")
                    }
                },
            ) {
                if (cross != null) {
                    Text("Target generation: ${cross.targetGeneration}  •  Blossom tag: ${cross.blossomTag}")
                    Text("Date: ${cross.crossDate}  •  Fruit set: ${if (cross.fruitSet) "Yes" else "Pending"}")
                    Text("Notes: ${cross.notes}")
                } else if (allCrosses.isEmpty()) {
                    Text("No cross events recorded yet.")
                } else {
                    allCrosses.take(5).forEach { c ->
                        Text("• ${c.code} (${c.targetGeneration}) — Tag ${c.blossomTag} [${c.crossDate}]")
                    }
                }
            }
        }
    }
}

@Composable
private fun PhenotypesTab(
    plantId: Long,
    phenotypes: List<PodPhenotype>,
    onAddPhenotypeClick: (Long) -> Unit,
    onOpenPodCamera: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onAddPhenotypeClick(plantId) }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Add Phenotype")
            }
            OutlinedButton(onClick = { onOpenPodCamera(plantId) }) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Capture Pod Photo")
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(phenotypes, key = { it.id }) { pod ->
                InfoCard("Pod Observation • ${pod.recordedDate}") {
                    Text("Color transitions: ${pod.colorTransitions}")
                    Text("Shape: ${pod.shape}  •  Heat: ${pod.heatRating110 ?: "-"}/10")
                    if (pod.flavorNotes.isNotBlank()) Text("Flavor: ${pod.flavorNotes}")
                    if (pod.photoPaths.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(pod.photoPaths) { path ->
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Pod photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(110.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeedsTab(
    plantId: Long,
    seedLots: List<SeedLot>,
    germinationBatches: List<GerminationBatch>,
    onAddSeedLotClick: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { onAddSeedLotClick(plantId) }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("New Seed Lot")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(seedLots, key = { it.id }) { lot ->
                val batches = germinationBatches.filter { it.seedLotId == lot.id }
                InfoCard("Lot ${lot.lotCode} (${lot.generation})") {
                    Text("Count: ${lot.seedCount} • Isolation: ${lot.isolationMethod} • Storage: ${lot.storageLocation}")
                    if (lot.viabilityPct != null) Text("Viability: ${lot.viabilityPct}%")
                    batches.forEach { b ->
                        Text("  ↳ Germ ${b.batchCode}: ${b.seedsSprouted}/${b.seedsSown} sprouted (${b.method}, ${b.tempC ?: "-"}°C)")
                    }
                }
            }
        }
    }
}

@Composable
private fun CareTab(
    plantId: Long,
    logs: List<CareAndEnvironmentLog>,
    onAddCareClick: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { onAddCareClick(plantId) }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Log Care / Environment")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(logs, key = { it.id }) { log ->
                InfoCard("${log.logType.uppercase()} • ${log.loggedAt.take(16)}") {
                    Text("Temp: ${log.tempC ?: "-"}°C • RH: ${log.humidityPct ?: "-"}% • pH: ${log.ph ?: "-"} • EC: ${log.ecMs ?: "-"} mS")
                    if (log.nutrientMix.isNotBlank()) Text("Nutrients: ${log.nutrientMix}")
                    if (log.notes.isNotBlank()) Text("Notes: ${log.notes}")
                }
            }
        }
    }
}

@Composable
private fun HarvestTab(
    plantId: Long,
    batches: List<HarvestAndSauceBatch>,
    onAddHarvestClick: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { onAddHarvestClick(plantId) }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Log Harvest / Sauce Batch")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(batches, key = { it.id }) { b ->
                InfoCard("${b.batchCode} • ${b.batchType} (${b.harvestDate})") {
                    Text("Pods: ${b.podCount} • Weight: ${b.weightGrams} g • Bottles: ${b.bottlesYielded ?: "-"}")
                    if (b.finalPh != null) Text("Final pH: ${b.finalPh} • Ferment: ${b.fermentationDays ?: 0} days")
                    if (b.ingredients.isNotBlank()) Text("Ingredients: ${b.ingredients}")
                    if (b.tastingNotes.isNotBlank()) Text("Tasting: ${b.tastingNotes}")
                }
            }
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                action?.invoke()
            }
            content()
        }
    }
}
