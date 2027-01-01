package com.pepperledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pepperledger.app.data.PepperCatalog
import com.pepperledger.app.ui.theme.GrowEmerald
import com.pepperledger.app.ui.theme.HabaneroContainer
import com.pepperledger.app.ui.theme.HabaneroEmber
import com.pepperledger.app.ui.theme.HairlineBorder
import com.pepperledger.app.ui.theme.InkMuted
import com.pepperledger.app.ui.theme.InkPrimary
import com.pepperledger.app.ui.theme.MossCard
import com.pepperledger.app.ui.theme.MossCardElevated
import com.pepperledger.app.ui.theme.ObsidianBg
import com.pepperledger.app.ui.theme.ScovilleAmber
import com.pepperledger.app.ui.theme.ScovilleCrimson
import uniffi.pepper_ffi.CareAndEnvironmentLog
import uniffi.pepper_ffi.CrossEvent
import uniffi.pepper_ffi.GerminationBatch
import uniffi.pepper_ffi.HarvestAndSauceBatch
import uniffi.pepper_ffi.Plant
import uniffi.pepper_ffi.PodPhenotype
import uniffi.pepper_ffi.SeedLot
import uniffi.pepper_ffi.Variety
import java.io.File
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

private val GROWTH_STAGES = listOf("Seedling", "Vegetative", "Flowering", "Fruiting", "Harvest")

@Composable
fun PlantDetailPane(
    state: PepperUiState,
    isCompact: Boolean = false,
    onSelectTab: (DetailTab) -> Unit,
    onOpenPodCamera: (Long) -> Unit,
    onAskGeminiClick: () -> Unit = {},
    onAddPhenotypeClick: (Long) -> Unit,
    onAddCareClick: (Long) -> Unit,
    onAddSeedLotClick: (Long) -> Unit,
    onAddHarvestClick: (Long) -> Unit,
    onAddCrossClick: () -> Unit,
    onDeletePlant: (Long) -> Unit = {},
    onDeletePhenotype: (Long, Long) -> Unit = { _, _ -> },
    onDeleteSeedLot: (Long) -> Unit = {},
    onDeleteCareLog: (Long, Long) -> Unit = { _, _ -> },
    onDeleteHarvest: (Long, Long) -> Unit = { _, _ -> },
    onDeleteCross: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val plant = state.selectedPlant
    if (plant == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Select a plant or scan a QR tag to view details.",
                style = MaterialTheme.typography.titleMedium,
                color = InkMuted,
            )
        }
        return
    }

    val variety = plant.varietyId?.let { vid -> state.varieties.firstOrNull { it.id == vid } }
    val cross = plant.crossEventId?.let { cid -> state.crossEvents.firstOrNull { it.id == cid } }
    var confirmAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        // Header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 14.dp else 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${plant.label} (${plant.generation})",
                    style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        variety?.species?.takeIf { it.isNotBlank() },
                        "${plant.locationZone} • ${plant.potSize}",
                        plant.qrSlug,
                    ).joinToString("  •  "),
                    style = if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onAskGeminiClick) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = "Ask Gemini",
                        tint = GrowEmerald,
                    )
                }
                IconButton(
                    onClick = {
                        confirmAction = "Delete plant \"${plant.label}\"?" to { onDeletePlant(plant.id) }
                    },
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete plant",
                        tint = ScovilleCrimson.copy(alpha = 0.85f),
                    )
                }
                OutlinedButton(
                    onClick = { onOpenPodCamera(plant.id) },
                    border = BorderStroke(1.dp, HabaneroEmber.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HabaneroEmber),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Pod Photo", modifier = Modifier.size(18.dp))
                    if (!isCompact) {
                        Spacer(Modifier.size(6.dp))
                        Text("Pod Photo")
                    }
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = state.selectedTab.ordinal,
            containerColor = ObsidianBg,
            contentColor = InkPrimary,
            edgePadding = if (isCompact) 8.dp else 20.dp,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[state.selectedTab.ordinal]),
                    height = 2.5.dp,
                    color = HabaneroEmber,
                )
            },
            divider = { HorizontalDivider(color = HairlineBorder) },
        ) {
            DetailTab.entries.forEach { tab ->
                val selected = state.selectedTab == tab
                Tab(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    text = {
                        Text(
                            text = tab.title,
                            maxLines = 1,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) HabaneroEmber else InkMuted,
                        )
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isCompact) 12.dp else 20.dp, vertical = 14.dp),
        ) {
            when (state.selectedTab) {
                DetailTab.OVERVIEW -> OverviewTab(
                    plant = plant,
                    variety = variety,
                    cross = cross,
                    allCrosses = state.crossEvents,
                    phenotypes = state.podPhenotypes,
                    seedLotsCount = state.seedLots.size,
                    harvestCount = state.harvestBatches.size,
                    isCompact = isCompact,
                    onAddCrossClick = onAddCrossClick,
                )
                DetailTab.PHENOTYPES -> PhenotypesTab(
                    plantId = plant.id,
                    phenotypes = state.podPhenotypes,
                    onAddPhenotypeClick = onAddPhenotypeClick,
                    onOpenPodCamera = onOpenPodCamera,
                    onDeletePhenotype = { pod ->
                        confirmAction = "Delete pod observation from ${pod.recordedDate}?" to {
                            onDeletePhenotype(pod.id, plant.id)
                        }
                    },
                )
                DetailTab.SEEDS -> SeedsTab(
                    plantId = plant.id,
                    seedLots = state.seedLots,
                    germinationBatches = state.germinationBatches,
                    onAddSeedLotClick = onAddSeedLotClick,
                    onDeleteSeedLot = { lot ->
                        confirmAction = "Delete seed lot \"${lot.lotCode}\"?" to {
                            onDeleteSeedLot(lot.id)
                        }
                    },
                )
                DetailTab.CARE -> CareTab(
                    plantId = plant.id,
                    logs = state.careLogs,
                    onAddCareClick = onAddCareClick,
                    onDeleteCareLog = { log ->
                        confirmAction = "Delete ${log.logType} log?" to {
                            onDeleteCareLog(log.id, plant.id)
                        }
                    },
                )
                DetailTab.HARVEST -> HarvestTab(
                    plantId = plant.id,
                    batches = state.harvestBatches,
                    onAddHarvestClick = onAddHarvestClick,
                    onDeleteHarvest = { batch ->
                        confirmAction = "Delete harvest batch \"${batch.batchCode}\"?" to {
                            onDeleteHarvest(batch.id, plant.id)
                        }
                    },
                )
            }
        }
    }

    confirmAction?.let { (message, action) ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text("Confirm Delete") },
            text = { Text(message) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ScovilleCrimson),
                    onClick = {
                        confirmAction = null
                        action()
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun OverviewTab(
    plant: Plant,
    variety: Variety?,
    cross: CrossEvent?,
    allCrosses: List<CrossEvent>,
    phenotypes: List<PodPhenotype>,
    seedLotsCount: Int,
    harvestCount: Int,
    isCompact: Boolean,
    onAddCrossClick: () -> Unit,
) {
    val context = LocalContext.current
    val allPhotos = phenotypes.flatMap { it.photoPaths }
    val latestHeatRating = phenotypes.firstNotNullOfOrNull { it.heatRating110 }
    val shuMax = variety?.heatShuMax ?: variety?.heatShuMin ?: latestHeatRating?.let { it * 200_000L }
    val daysGrown = runCatching {
        ChronoUnit.DAYS.between(LocalDate.parse(plant.plantedDate), LocalDate.now()).coerceAtLeast(0)
    }.getOrNull()

    val lookupName = variety?.name ?: plant.label
    var referencePhoto by remember(lookupName) {
        mutableStateOf(PepperCatalog.cachedImageFile(context, lookupName))
    }
    LaunchedEffect(lookupName) {
        if (referencePhoto == null) {
            referencePhoto = PepperCatalog.getOrFetchWikiImage(context, lookupName)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (allPhotos.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(allPhotos) { path ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            color = Color(0xFF101513),
                        ) {
                            AsyncImage(
                                model = File(path),
                                contentDescription = "Pod photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(
                                        width = if (isCompact) 220.dp else 260.dp,
                                        height = if (isCompact) 200.dp else 240.dp,
                                    )
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                    }
                }
            }
        } else if (referencePhoto != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    color = Color(0xFF101513),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = referencePhoto,
                            contentDescription = "Reference photo for $lookupName",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCompact) 260.dp else 320.dp)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xCC0E1311),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "Wikipedia ref photo",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        // SHU Heat Bar card
        item {
            ShuHeatBarCard(
                shuValue = shuMax,
                heatRating110 = latestHeatRating,
            )
        }

        // Practical grower summary row (no probe-only readings)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile(
                    label = "Days",
                    value = daysGrown?.toString() ?: "—",
                    subtext = "Grown",
                    icon = Icons.Default.CalendarToday,
                    accent = GrowEmerald,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Pods",
                    value = phenotypes.size.toString(),
                    subtext = "Logged",
                    icon = Icons.Default.PhotoLibrary,
                    accent = HabaneroEmber,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Seeds",
                    value = seedLotsCount.toString(),
                    subtext = "Lots",
                    icon = Icons.Default.Grain,
                    accent = ScovilleAmber,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Harvest",
                    value = harvestCount.toString(),
                    subtext = "Batches",
                    icon = Icons.Default.Inventory2,
                    accent = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Growth Stage Timeline
        item {
            GrowthStageTimelineCard(status = plant.status)
        }

        item {
            InfoCard("Plant Record") {
                Text("Status: ${plant.status}", color = InkPrimary)
                Text("Pot size: ${plant.potSize}  •  Zone: ${plant.locationZone}", color = InkMuted)
                Text("Planted: ${plant.plantedDate}  •  QR: ${plant.qrSlug}", color = InkMuted)
                if (plant.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(plant.notes, color = InkPrimary)
                }
            }
        }

        if (variety != null) {
            item {
                InfoCard("Variety: ${variety.name}") {
                    Text("Species: ${variety.species}  •  Origin: ${variety.origin}", color = InkMuted)
                    Text(
                        "Heat (SHU): ${variety.heatShuMin ?: "?"} – ${variety.heatShuMax ?: "?"}  •  Maturity: ${variety.daysToMaturity ?: "?"} days",
                        color = InkMuted,
                    )
                    if (variety.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(variety.description, color = InkPrimary)
                    }
                }
            }
        }

        item {
            InfoCard(
                title = if (cross != null) "Parentage Cross: ${cross.code}" else "Cross Events (F1–F8)",
                action = {
                    OutlinedButton(
                        onClick = onAddCrossClick,
                        border = BorderStroke(1.dp, GrowEmerald.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GrowEmerald),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Log Cross")
                    }
                },
            ) {
                if (cross != null) {
                    Text("Target generation: ${cross.targetGeneration}  •  Blossom tag: ${cross.blossomTag}", color = InkPrimary)
                    Text("Date: ${cross.crossDate}  •  Fruit set: ${if (cross.fruitSet) "Yes" else "Pending"}", color = InkMuted)
                    if (cross.notes.isNotBlank()) Text(cross.notes, color = InkMuted)
                } else if (allCrosses.isEmpty()) {
                    Text("No cross events recorded yet.", color = InkMuted)
                } else {
                    allCrosses.take(5).forEach { c ->
                        Text("• ${c.code} (${c.targetGeneration}) — Tag ${c.blossomTag} [${c.crossDate}]", color = InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShuHeatBarCard(
    shuValue: Long?,
    heatRating110: Long?,
) {
    val maxScale = 2_200_000f
    val fraction = when {
        shuValue != null -> (shuValue.toFloat() / maxScale).coerceIn(0.05f, 1f)
        heatRating110 != null -> (heatRating110.toFloat() / 10f).coerceIn(0.05f, 1f)
        else -> 0.08f
    }
    val labelText = when {
        shuValue != null -> {
            val formatted = NumberFormat.getIntegerInstance(Locale.US).format(shuValue)
            val tier = when {
                shuValue >= 1_000_000 -> "Superhot"
                shuValue >= 350_000 -> "Extremely Hot"
                shuValue >= 100_000 -> "Very Hot"
                shuValue >= 30_000 -> "Hot"
                else -> "Mild–Medium"
            }
            "$formatted SHU ($tier)"
        }
        heatRating110 != null -> "Heat Rating $heatRating110 / 10"
        else -> "Heat data not recorded yet"
    }

    InfoCard("SHU Heat Bar", icon = Icons.Default.LocalFireDepartment, iconTint = HabaneroEmber) {
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color(0xFF281A16)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(ScovilleAmber, HabaneroEmber, ScovilleCrimson),
                        ),
                    ),
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subtext: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MossCard,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkPrimary,
                maxLines = 1,
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GrowthStageTimelineCard(status: String) {
    val normalized = status.lowercase(Locale.US)
    val activeIndex = when {
        normalized.contains("harvest") || normalized.contains("ripe") -> 4
        normalized.contains("fruit") || normalized.contains("pod") -> 3
        normalized.contains("flower") || normalized.contains("bloom") -> 2
        normalized.contains("veg") || normalized.contains("active") || normalized.contains("grow") -> 1
        else -> 0
    }

    InfoCard("Growth Stage", icon = Icons.Default.Timeline, iconTint = GrowEmerald) {
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GROWTH_STAGES.forEachIndexed { idx, stage ->
                val done = idx < activeIndex
                val current = idx == activeIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(
                                    if (idx == 0) Color.Transparent
                                    else if (idx <= activeIndex) GrowEmerald
                                    else HairlineBorder,
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .size(if (current) 12.dp else 9.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        current -> HabaneroEmber
                                        done -> GrowEmerald
                                        else -> HairlineBorder
                                    },
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(
                                    if (idx == GROWTH_STAGES.lastIndex) Color.Transparent
                                    else if (idx < activeIndex) GrowEmerald
                                    else HairlineBorder,
                                ),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stage,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                        color = if (current) InkPrimary else InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhenotypesTab(
    plantId: Long,
    phenotypes: List<PodPhenotype>,
    onAddPhenotypeClick: (Long) -> Unit,
    onOpenPodCamera: (Long) -> Unit,
    onDeletePhenotype: (PodPhenotype) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { onAddPhenotypeClick(plantId) },
                colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Add Phenotype")
            }
            OutlinedButton(
                onClick = { onOpenPodCamera(plantId) },
                border = BorderStroke(1.dp, GrowEmerald.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GrowEmerald),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Capture Pod Photo")
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(phenotypes, key = { it.id }) { pod ->
                InfoCard(
                    title = "Pod Observation • ${pod.recordedDate}",
                    action = {
                        IconButton(onClick = { onDeletePhenotype(pod) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ScovilleCrimson.copy(alpha = 0.8f))
                        }
                    },
                ) {
                    Text("Color transitions: ${pod.colorTransitions}", color = InkPrimary)
                    Text("Shape: ${pod.shape}  •  Heat: ${pod.heatRating110 ?: "-"}/10", color = InkMuted)
                    if (pod.flavorNotes.isNotBlank()) Text("Flavor: ${pod.flavorNotes}", color = InkMuted)
                    if (pod.photoPaths.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(pod.photoPaths) { path ->
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Pod photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(RoundedCornerShape(10.dp)),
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
    onDeleteSeedLot: (SeedLot) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { onAddSeedLotClick(plantId) },
            colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
            shape = RoundedCornerShape(10.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("New Seed Lot")
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(seedLots, key = { it.id }) { lot ->
                val batches = germinationBatches.filter { it.seedLotId == lot.id }
                InfoCard(
                    title = "Lot ${lot.lotCode} (${lot.generation})",
                    action = {
                        IconButton(onClick = { onDeleteSeedLot(lot) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ScovilleCrimson.copy(alpha = 0.8f))
                        }
                    },
                ) {
                    Text("Count: ${lot.seedCount} • Isolation: ${lot.isolationMethod} • Storage: ${lot.storageLocation}", color = InkPrimary)
                    if (lot.viabilityPct != null) Text("Viability: ${lot.viabilityPct}%", color = GrowEmerald)
                    batches.forEach { b ->
                        Text(
                            "  ↳ Germ ${b.batchCode}: ${b.seedsSprouted}/${b.seedsSown} sprouted (${b.method}, ${b.tempC ?: "-"}°C)",
                            color = InkMuted,
                        )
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
    onDeleteCareLog: (CareAndEnvironmentLog) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { onAddCareClick(plantId) },
            colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
            shape = RoundedCornerShape(10.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Log Care / Environment")
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(logs, key = { it.id }) { log ->
                InfoCard(
                    title = "${log.logType.uppercase()} • ${log.loggedAt.take(16)}",
                    action = {
                        IconButton(onClick = { onDeleteCareLog(log) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ScovilleCrimson.copy(alpha = 0.8f))
                        }
                    },
                ) {
                    Text(
                        "Temp: ${log.tempC ?: "-"}°C • RH: ${log.humidityPct ?: "-"}% • pH: ${log.ph ?: "-"} • EC: ${log.ecMs ?: "-"} mS",
                        color = InkPrimary,
                    )
                    if (log.nutrientMix.isNotBlank()) Text("Nutrients: ${log.nutrientMix}", color = GrowEmerald)
                    if (log.notes.isNotBlank()) Text("Notes: ${log.notes}", color = InkMuted)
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
    onDeleteHarvest: (HarvestAndSauceBatch) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { onAddHarvestClick(plantId) },
            colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
            shape = RoundedCornerShape(10.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(6.dp))
            Text("Log Harvest / Sauce Batch")
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(batches, key = { it.id }) { b ->
                InfoCard(
                    title = "${b.batchCode} • ${b.batchType} (${b.harvestDate})",
                    action = {
                        IconButton(onClick = { onDeleteHarvest(b) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ScovilleCrimson.copy(alpha = 0.8f))
                        }
                    },
                ) {
                    Text("Pods: ${b.podCount} • Weight: ${b.weightGrams} g • Bottles: ${b.bottlesYielded ?: "-"}", color = InkPrimary)
                    if (b.finalPh != null) Text("Final pH: ${b.finalPh} • Ferment: ${b.fermentationDays ?: 0} days", color = GrowEmerald)
                    if (b.ingredients.isNotBlank()) Text("Ingredients: ${b.ingredients}", color = InkMuted)
                    if (b.tastingNotes.isNotBlank()) Text("Tasting: ${b.tastingNotes}", color = InkMuted)
                }
            }
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    icon: ImageVector? = null,
    iconTint: Color = GrowEmerald,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MossCard,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f),
                )
                action?.invoke()
            }
            content()
        }
    }
}
