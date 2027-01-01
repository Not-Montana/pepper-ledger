package com.pepperledger.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pepperledger.app.BuildConfig
import com.pepperledger.app.ui.theme.GreenhousePanel
import com.pepperledger.app.ui.theme.HabaneroEmber
import com.pepperledger.app.ui.theme.HairlineBorder
import com.pepperledger.app.ui.theme.InkPrimary
import com.pepperledger.app.ui.theme.ObsidianBg
import com.pepperledger.app.ui.theme.ScovilleCrimson
import com.pepperledger.app.util.AppUpdater
import com.pepperledger.app.util.ReleaseInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PepperLedgerApp(viewModel: PepperViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showQrScanner by remember { mutableStateOf(false) }
    var cameraTargetPlantId by remember { mutableStateOf<Long?>(null) }
    var showAddPlant by remember { mutableStateOf(false) }
    var phenotypePlantId by remember { mutableStateOf<Long?>(null) }
    var carePlantId by remember { mutableStateOf<Long?>(null) }
    var seedPlantId by remember { mutableStateOf<Long?>(null) }
    var harvestPlantId by remember { mutableStateOf<Long?>(null) }
    var showAddCross by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var startupUpdate by remember { mutableStateOf<ReleaseInfo?>(null) }
    var showGeminiSettings by remember { mutableStateOf(false) }
    var showAskGemini by remember { mutableStateOf(false) }
    var showSmartAdd by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var showDetailOnCompact by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val latest = AppUpdater.checkLatestRelease()
            if (latest?.isNewer == true) {
                startupUpdate = latest
                showUpdateDialog = true
            }
        } catch (_: Exception) {
            // Stay silent when offline or if GitHub is unreachable at startup.
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 700.dp || maxHeight > maxWidth

        BackHandler(enabled = isCompact && showDetailOnCompact) {
            showDetailOnCompact = false
        }

        Scaffold(
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        navigationIcon = {
                            if (isCompact && showDetailOnCompact) {
                                IconButton(onClick = { showDetailOnCompact = false }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to plants",
                                    )
                                }
                            }
                        },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = HabaneroEmber,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isCompact) {
                                        "Pepper Ledger (v${BuildConfig.VERSION_NAME})"
                                    } else {
                                        "Pepper Ledger  •  v${BuildConfig.VERSION_NAME}"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = GreenhousePanel,
                            titleContentColor = InkPrimary,
                            navigationIconContentColor = InkPrimary,
                            actionIconContentColor = InkPrimary,
                        ),
                        actions = {
                            IconButton(onClick = { showQrScanner = true }) {
                                Icon(
                                    Icons.Default.QrCodeScanner,
                                    contentDescription = "Scan Plant QR",
                                    tint = HabaneroEmber,
                                )
                            }
                            if (!isCompact) {
                                IconButton(onClick = { viewModel.generateAndPrintQrSheet(context, shareInstead = false) }) {
                                    Icon(Icons.Default.Print, contentDescription = "Print QR Label Sheet")
                                }
                            }
                            Box {
                                IconButton(onClick = { showExportMenu = true }) {
                                    Icon(Icons.Default.Download, contentDescription = "Export & Share")
                                }
                                DropdownMenu(
                                    expanded = showExportMenu,
                                    onDismissRequest = { showExportMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Print QR Labels (PDF)") },
                                        leadingIcon = { Icon(Icons.Default.Print, null) },
                                        onClick = {
                                            showExportMenu = false
                                            viewModel.generateAndPrintQrSheet(context, shareInstead = false)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share QR Labels (PDF)") },
                                        leadingIcon = { Icon(Icons.Default.Share, null) },
                                        onClick = {
                                            showExportMenu = false
                                            viewModel.generateAndPrintQrSheet(context, shareInstead = true)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Export Full Backup (JSON)") },
                                        leadingIcon = { Icon(Icons.Default.Download, null) },
                                        onClick = {
                                            showExportMenu = false
                                            viewModel.exportAndShareJson(context)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Export Full Backup (CSV)") },
                                        leadingIcon = { Icon(Icons.Default.Download, null) },
                                        onClick = {
                                            showExportMenu = false
                                            viewModel.exportAndShareCsv(context)
                                        },
                                    )
                                    HorizontalDivider(color = HairlineBorder)
                                    DropdownMenuItem(
                                        text = { Text("Load Demo Data") },
                                        leadingIcon = { Icon(Icons.Default.Science, null) },
                                        onClick = {
                                            showExportMenu = false
                                            viewModel.loadDemoData()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clear All Data", color = ScovilleCrimson) },
                                        leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = ScovilleCrimson) },
                                        onClick = {
                                            showExportMenu = false
                                            showClearAllConfirm = true
                                        },
                                    )
                                    HorizontalDivider(color = HairlineBorder)
                                    DropdownMenuItem(
                                        text = { Text("AI Settings (Gemini)") },
                                        leadingIcon = { Icon(Icons.Default.AutoAwesome, null) },
                                        onClick = {
                                            showExportMenu = false
                                            showGeminiSettings = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Check for Updates") },
                                        leadingIcon = { Icon(Icons.Default.SystemUpdate, null) },
                                        onClick = {
                                            showExportMenu = false
                                            startupUpdate = null
                                            showUpdateDialog = true
                                        },
                                    )
                                }
                            }
                        },
                    )
                    HorizontalDivider(color = HairlineBorder)
                }
            },
        ) { padding ->
            if (isCompact) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    if (showDetailOnCompact && state.selectedPlant != null) {
                        PlantDetailPane(
                            state = state,
                            isCompact = true,
                            onSelectTab = viewModel::selectTab,
                            onOpenPodCamera = { id -> cameraTargetPlantId = id },
                            onAskGeminiClick = { showAskGemini = true },
                            onAddPhenotypeClick = { id -> phenotypePlantId = id },
                            onAddCareClick = { id -> carePlantId = id },
                            onAddSeedLotClick = { id -> seedPlantId = id },
                            onAddHarvestClick = { id -> harvestPlantId = id },
                            onAddCrossClick = { showAddCross = true },
                            onDeletePlant = { id ->
                                viewModel.deletePlant(id)
                                showDetailOnCompact = false
                            },
                            onDeletePhenotype = viewModel::deletePodPhenotype,
                            onDeleteSeedLot = viewModel::deleteSeedLot,
                            onDeleteCareLog = viewModel::deleteCareLog,
                            onDeleteHarvest = viewModel::deleteHarvestBatch,
                            onDeleteCross = viewModel::deleteCrossEvent,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        PlantListPane(
                            plants = state.plants,
                            varieties = state.varieties,
                            selectedPlantId = state.selectedPlant?.id,
                            searchQuery = state.searchQuery,
                            generationFilter = state.generationFilter,
                            zoneFilter = state.zoneFilter,
                            availableZones = state.availableZones,
                            onSearchChange = viewModel::setSearchQuery,
                            onGenerationFilterChange = viewModel::setGenerationFilter,
                            onZoneFilterChange = viewModel::setZoneFilter,
                            onSelectPlant = { id ->
                                viewModel.selectPlant(id)
                                showDetailOnCompact = true
                            },
                            onScanQrClick = { showQrScanner = true },
                            onSmartAddClick = { showSmartAdd = true },
                            onAddPlantClick = { showAddPlant = true },
                            onLoadDemoClick = viewModel::loadDemoData,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    PlantListPane(
                        plants = state.plants,
                        varieties = state.varieties,
                        selectedPlantId = state.selectedPlant?.id,
                        searchQuery = state.searchQuery,
                        generationFilter = state.generationFilter,
                        zoneFilter = state.zoneFilter,
                        availableZones = state.availableZones,
                        onSearchChange = viewModel::setSearchQuery,
                        onGenerationFilterChange = viewModel::setGenerationFilter,
                        onZoneFilterChange = viewModel::setZoneFilter,
                        onSelectPlant = viewModel::selectPlant,
                        onScanQrClick = { showQrScanner = true },
                        onSmartAddClick = { showSmartAdd = true },
                        onAddPlantClick = { showAddPlant = true },
                        onLoadDemoClick = viewModel::loadDemoData,
                        modifier = Modifier.width(360.dp),
                    )

                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        color = HairlineBorder,
                    )

                    PlantDetailPane(
                        state = state,
                        isCompact = false,
                        onSelectTab = viewModel::selectTab,
                        onOpenPodCamera = { id -> cameraTargetPlantId = id },
                        onAskGeminiClick = { showAskGemini = true },
                        onAddPhenotypeClick = { id -> phenotypePlantId = id },
                        onAddCareClick = { id -> carePlantId = id },
                        onAddSeedLotClick = { id -> seedPlantId = id },
                        onAddHarvestClick = { id -> harvestPlantId = id },
                        onAddCrossClick = { showAddCross = true },
                        onDeletePlant = viewModel::deletePlant,
                        onDeletePhenotype = viewModel::deletePodPhenotype,
                        onDeleteSeedLot = viewModel::deleteSeedLot,
                        onDeleteCareLog = viewModel::deleteCareLog,
                        onDeleteHarvest = viewModel::deleteHarvestBatch,
                        onDeleteCross = viewModel::deleteCrossEvent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            onQrDetected = { slug ->
                showQrScanner = false
                viewModel.handleQrScanned(slug)
                showDetailOnCompact = true
            },
            onDismiss = { showQrScanner = false },
        )
    }

    cameraTargetPlantId?.let { pid ->
        PodCameraDialog(
            plantId = pid,
            onPhotoCaptured = { path ->
                cameraTargetPlantId = null
                viewModel.attachPhotoToPhenotype(pid, path)
            },
            onDismiss = { cameraTargetPlantId = null },
        )
    }

    if (showAddPlant) {
        AddPlantDialog(
            onSave = { label, gen, pot, zone, qr, notes, status, catalog, customName, customSpecies, customShu ->
                showAddPlant = false
                viewModel.addPlant(
                    label = label,
                    generation = gen,
                    potSize = pot,
                    zone = zone,
                    qrSlug = qr,
                    notes = notes,
                    status = status,
                    catalogPepper = catalog,
                    customVarietyName = customName,
                    customSpecies = customSpecies,
                    customShuMax = customShu,
                )
            },
            onDismiss = { showAddPlant = false },
        )
    }

    phenotypePlantId?.let { pid ->
        AddPhenotypeDialog(
            onSave = { colors, shape, heat, flavor ->
                phenotypePlantId = null
                viewModel.addPodPhenotype(pid, emptyList(), colors, shape, heat, flavor)
            },
            onDismiss = { phenotypePlantId = null },
        )
    }

    carePlantId?.let { pid ->
        AddCareLogDialog(
            defaultZone = state.selectedPlant?.locationZone ?: "",
            onSave = { type, temp, rh, ph, ec, mix, notes ->
                carePlantId = null
                viewModel.addCareLog(pid, state.selectedPlant?.locationZone ?: "", type, temp, rh, ph, ec, mix, notes)
            },
            onDismiss = { carePlantId = null },
        )
    }

    seedPlantId?.let { pid ->
        AddSeedLotDialog(
            onSave = { code, gen, iso, count, storage ->
                seedPlantId = null
                viewModel.addSeedLot(pid, code, gen, iso, count, storage)
            },
            onDismiss = { seedPlantId = null },
        )
    }

    harvestPlantId?.let { pid ->
        AddHarvestDialog(
            onSave = { code, type, pods, grams, ingredients, notes ->
                harvestPlantId = null
                viewModel.addHarvestBatch(pid, code, type, pods, grams, ingredients, notes)
            },
            onDismiss = { harvestPlantId = null },
        )
    }

    if (showAddCross) {
        AddCrossDialog(
            onSave = { code, gen, tag, notes ->
                showAddCross = false
                viewModel.addCrossEvent(code, gen, tag, notes)
            },
            onDismiss = { showAddCross = false },
        )
    }

    if (showUpdateDialog) {
        UpdateDialog(
            initialRelease = startupUpdate,
            onDismiss = {
                showUpdateDialog = false
                startupUpdate = null
            },
        )
    }

    if (showGeminiSettings) {
        GeminiSettingsDialog(
            onSaved = { showGeminiSettings = false },
            onDismiss = { showGeminiSettings = false },
        )
    }

    if (showAskGemini) {
        state.selectedPlant?.let { plant ->
            val variety = plant.varietyId?.let { vid -> state.varieties.firstOrNull { it.id == vid } }
            AskGeminiDialog(
                plant = plant,
                variety = variety,
                phenotypes = state.podPhenotypes,
                onOpenSettings = {
                    showAskGemini = false
                    showGeminiSettings = true
                },
                onDismiss = { showAskGemini = false },
            )
        }
    }

    if (showSmartAdd) {
        SmartAddPlantDialog(
            onSave = { label, gen, pot, zone, notes, status, variety ->
                showSmartAdd = false
                viewModel.addPlant(
                    label = label,
                    generation = gen,
                    potSize = pot,
                    zone = zone,
                    qrSlug = "",
                    notes = notes,
                    status = status,
                    catalogPepper = variety,
                )
                showDetailOnCompact = true
            },
            onOpenSettings = {
                showSmartAdd = false
                showGeminiSettings = true
            },
            onDismiss = { showSmartAdd = false },
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("Clear All Data?") },
            text = { Text("This will permanently delete all plants, varieties, crosses, pod logs, seed lots, care logs, and harvest batches from this device.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ScovilleCrimson),
                    onClick = {
                        showClearAllConfirm = false
                        showDetailOnCompact = false
                        viewModel.clearAllData()
                    },
                ) { Text("Clear Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text("Cancel") }
            },
        )
    }
}
