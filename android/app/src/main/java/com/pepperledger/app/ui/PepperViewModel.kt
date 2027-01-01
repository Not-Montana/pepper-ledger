package com.pepperledger.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pepperledger.app.data.CatalogPepper
import com.pepperledger.app.data.PepperRepository
import com.pepperledger.app.util.AndroidIntegration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uniffi.pepper_ffi.CareAndEnvironmentLog
import uniffi.pepper_ffi.CrossEvent
import uniffi.pepper_ffi.GerminationBatch
import uniffi.pepper_ffi.HarvestAndSauceBatch
import uniffi.pepper_ffi.NewCareAndEnvironmentLog
import uniffi.pepper_ffi.NewCrossEvent
import uniffi.pepper_ffi.NewGerminationBatch
import uniffi.pepper_ffi.NewHarvestAndSauceBatch
import uniffi.pepper_ffi.NewPlant
import uniffi.pepper_ffi.NewPodPhenotype
import uniffi.pepper_ffi.NewSeedLot
import uniffi.pepper_ffi.NewVariety
import uniffi.pepper_ffi.Plant
import uniffi.pepper_ffi.PodPhenotype
import uniffi.pepper_ffi.QrLabelItem
import uniffi.pepper_ffi.SeedLot
import uniffi.pepper_ffi.Variety
import java.io.File
import java.time.LocalDate
import java.time.OffsetDateTime

enum class DetailTab(val title: String) {
    OVERVIEW("Overview"),
    PHENOTYPES("Pods & Photos"),
    SEEDS("Seeds & Germ"),
    CARE("Care & Env"),
    HARVEST("Harvest & Sauce"),
}

data class PepperUiState(
    val isLoading: Boolean = true,
    val statusMessage: String? = null,
    val schemaVersion: Long = 0,
    val varieties: List<Variety> = emptyList(),
    val crossEvents: List<CrossEvent> = emptyList(),
    val plants: List<Plant> = emptyList(),
    val selectedPlantId: Long? = null,
    val selectedTab: DetailTab = DetailTab.OVERVIEW,
    val generationFilter: String? = null,
    val zoneFilter: String? = null,
    val searchQuery: String = "",
    val podPhenotypes: List<PodPhenotype> = emptyList(),
    val seedLots: List<SeedLot> = emptyList(),
    val germinationBatches: List<GerminationBatch> = emptyList(),
    val careLogs: List<CareAndEnvironmentLog> = emptyList(),
    val harvestBatches: List<HarvestAndSauceBatch> = emptyList(),
    val lastExportFile: File? = null,
) {
    val selectedPlant: Plant?
        get() = plants.firstOrNull { it.id == selectedPlantId } ?: plants.firstOrNull()

    val availableZones: List<String>
        get() = plants.map { it.locationZone }.filter { it.isNotBlank() }.distinct().sorted()
}

class PepperViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = PepperRepository(application)
    private val _state = MutableStateFlow(PepperUiState())
    val state: StateFlow<PepperUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            refreshAll()
        }
    }

    fun clearStatus() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
        refreshPlantsOnly()
    }

    fun setGenerationFilter(generation: String?) {
        _state.update { it.copy(generationFilter = generation) }
        refreshPlantsOnly()
    }

    fun setZoneFilter(zone: String?) {
        _state.update { it.copy(zoneFilter = zone) }
        refreshPlantsOnly()
    }

    fun selectPlant(plantId: Long) {
        _state.update { it.copy(selectedPlantId = plantId) }
        viewModelScope.launch(Dispatchers.IO) {
            reloadPlantDetails(plantId)
        }
    }

    fun selectTab(tab: DetailTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun handleQrScanned(slug: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val found = repo.getPlantByQrSlug(slug.trim())
            if (found != null) {
                _state.update {
                    it.copy(
                        selectedPlantId = found.id,
                        generationFilter = null,
                        zoneFilter = null,
                        searchQuery = "",
                        statusMessage = "Opened ${found.label} (${found.qrSlug})",
                    )
                }
                refreshAll(preferredPlantId = found.id)
            } else {
                _state.update { it.copy(statusMessage = "No plant found for QR: $slug") }
            }
        }
    }

    fun addPlant(
        label: String,
        generation: String,
        potSize: String,
        zone: String,
        qrSlug: String,
        notes: String,
        status: String = "Vegetative",
        catalogPepper: CatalogPepper? = null,
        customVarietyName: String = "",
        customSpecies: String = "",
        customShuMax: Long? = null,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val varietyId: Long? = resolveOrCreateVariety(
                    catalogPepper = catalogPepper,
                    customVarietyName = customVarietyName,
                    customSpecies = customSpecies,
                    customShuMax = customShuMax,
                )
                repo.createPlant(
                    NewPlant(
                        varietyId = varietyId,
                        crossEventId = null,
                        label = label,
                        generation = generation,
                        potSize = potSize,
                        locationZone = zone,
                        qrSlug = qrSlug.ifBlank { "PL-${System.currentTimeMillis()}" },
                        plantedDate = LocalDate.now().toString(),
                        status = status,
                        notes = notes,
                    ),
                )
            }.onSuccess { created ->
                refreshAll(preferredPlantId = created.id)
                _state.update { it.copy(statusMessage = "Added ${created.label}") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    private fun resolveOrCreateVariety(
        catalogPepper: CatalogPepper?,
        customVarietyName: String,
        customSpecies: String,
        customShuMax: Long?,
    ): Long? {
        val targetName = (catalogPepper?.name ?: customVarietyName).trim()
        if (targetName.isEmpty()) return null

        val existing = repo.listVarieties().firstOrNull {
            it.name.equals(targetName, ignoreCase = true)
        }
        if (existing != null) return existing.id

        val created = if (catalogPepper != null) {
            repo.createVariety(
                NewVariety(
                    name = catalogPepper.name,
                    species = catalogPepper.species,
                    origin = catalogPepper.origin,
                    heatShuMin = catalogPepper.heatShuMin,
                    heatShuMax = catalogPepper.heatShuMax,
                    daysToMaturity = catalogPepper.daysToMaturity,
                    description = catalogPepper.description,
                ),
            )
        } else {
            repo.createVariety(
                NewVariety(
                    name = targetName,
                    species = customSpecies.ifBlank { "Capsicum chinense" },
                    origin = "Custom",
                    heatShuMin = null,
                    heatShuMax = customShuMax,
                    daysToMaturity = null,
                    description = "",
                ),
            )
        }
        return created.id
    }

    fun addPodPhenotype(
        plantId: Long,
        photoPaths: List<String>,
        colorTransitions: String,
        shape: String,
        heatRating: Long?,
        flavorNotes: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.createPodPhenotype(
                    NewPodPhenotype(
                        plantId = plantId,
                        recordedDate = LocalDate.now().toString(),
                        photoPaths = photoPaths,
                        colorTransitions = colorTransitions,
                        shape = shape,
                        lengthMm = null,
                        widthMm = null,
                        wallThickness = "medium",
                        heatRating110 = heatRating,
                        flavorNotes = flavorNotes,
                        aromaNotes = "",
                    ),
                )
            }.onSuccess {
                reloadPlantDetails(plantId)
                _state.update { it.copy(statusMessage = "Saved pod phenotype") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun attachPhotoToPhenotype(plantId: Long, photoPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val existing = repo.listPodPhenotypes(plantId)
                if (existing.isNotEmpty()) {
                    val latest = existing.first()
                    repo.updatePodPhenotype(
                        latest.copy(photoPaths = latest.photoPaths + photoPath),
                    )
                } else {
                    repo.createPodPhenotype(
                        NewPodPhenotype(
                            plantId = plantId,
                            recordedDate = LocalDate.now().toString(),
                            photoPaths = listOf(photoPath),
                            colorTransitions = "pending observation",
                            shape = "",
                            lengthMm = null,
                            widthMm = null,
                            wallThickness = "",
                            heatRating110 = null,
                            flavorNotes = "",
                            aromaNotes = "",
                        ),
                    )
                }
            }.onSuccess {
                reloadPlantDetails(plantId)
                _state.update { it.copy(statusMessage = "Pod photo saved") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Photo save failed: ${err.message}") }
            }
        }
    }

    fun addCareLog(
        plantId: Long,
        zone: String,
        logType: String,
        tempC: Double?,
        humidityPct: Double?,
        ph: Double?,
        ecMs: Double?,
        nutrientMix: String,
        notes: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.createCareLog(
                    NewCareAndEnvironmentLog(
                        plantId = plantId,
                        locationZone = zone,
                        loggedAt = OffsetDateTime.now().toString(),
                        logType = logType,
                        tempC = tempC,
                        humidityPct = humidityPct,
                        ph = ph,
                        ecMs = ecMs,
                        ppfd = null,
                        nutrientMix = nutrientMix,
                        notes = notes,
                    ),
                )
            }.onSuccess {
                reloadPlantDetails(plantId)
                _state.update { it.copy(statusMessage = "Care log added") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun addHarvestBatch(
        plantId: Long,
        batchCode: String,
        batchType: String,
        podCount: Long,
        weightGrams: Double,
        ingredients: String,
        tastingNotes: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.createHarvestBatch(
                    NewHarvestAndSauceBatch(
                        batchCode = batchCode,
                        harvestDate = LocalDate.now().toString(),
                        batchType = batchType,
                        plantId = plantId,
                        podCount = podCount,
                        weightGrams = weightGrams,
                        ingredients = ingredients,
                        fermentationDays = null,
                        finalPh = null,
                        bottlesYielded = null,
                        heatRating110 = null,
                        tastingNotes = tastingNotes,
                    ),
                )
            }.onSuccess {
                reloadPlantDetails(plantId)
                _state.update { it.copy(statusMessage = "Harvest/sauce batch saved") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun addSeedLot(
        sourcePlantId: Long,
        lotCode: String,
        generation: String,
        isolationMethod: String,
        seedCount: Long,
        storageLocation: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.createSeedLot(
                    NewSeedLot(
                        lotCode = lotCode,
                        varietyId = null,
                        crossEventId = null,
                        sourcePlantId = sourcePlantId,
                        generation = generation,
                        harvestDate = LocalDate.now().toString(),
                        isolationMethod = isolationMethod,
                        seedCount = seedCount,
                        viabilityPct = null,
                        storageLocation = storageLocation,
                        notes = "",
                    ),
                )
            }.onSuccess {
                refreshAll(preferredPlantId = sourcePlantId)
                _state.update { it.copy(statusMessage = "Seed lot created") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun addCrossEvent(
        code: String,
        targetGen: String,
        blossomTag: String,
        notes: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.createCrossEvent(
                    NewCrossEvent(
                        code = code,
                        seedParentVarietyId = null,
                        pollenParentVarietyId = null,
                        seedParentPlantId = null,
                        pollenParentPlantId = null,
                        targetGeneration = targetGen,
                        blossomTag = blossomTag,
                        crossDate = LocalDate.now().toString(),
                        pollinationMethod = "hand-pollinated",
                        fruitSet = false,
                        notes = notes,
                    ),
                )
            }.onSuccess {
                refreshAll()
                _state.update { it.copy(statusMessage = "Cross event saved") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun generateAndPrintQrSheet(context: Context, shareInstead: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val plants = _state.value.plants
                val varietyMap = _state.value.varieties.associateBy { it.id }
                val items = plants.map { p ->
                    QrLabelItem(
                        title = p.label,
                        subtitle = p.varietyId?.let { varietyMap[it]?.name } ?: p.potSize,
                        generation = p.generation,
                        zone = p.locationZone,
                        qrSlug = p.qrSlug,
                    )
                }
                val pdfBytes = repo.buildQrLabelPdf(items)
                AndroidIntegration.writeExportFile(
                    context,
                    "pepper-qr-labels-${LocalDate.now()}.pdf",
                    pdfBytes,
                )
            }.onSuccess { file ->
                _state.update {
                    it.copy(lastExportFile = file, statusMessage = "Generated ${file.name}")
                }
                viewModelScope.launch(Dispatchers.Main) {
                    if (shareInstead) {
                        AndroidIntegration.shareFile(
                            context,
                            file,
                            "application/pdf",
                            "Share QR Label Sheet",
                        )
                    } else {
                        AndroidIntegration.printPdf(context, file, "Pepper Ledger QR Labels")
                    }
                }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "PDF failed: ${err.message}") }
            }
        }
    }

    fun exportAndShareJson(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = repo.exportJson()
                AndroidIntegration.writeExportText(
                    context,
                    "pepper-ledger-backup-${LocalDate.now()}.json",
                    json,
                )
            }.onSuccess { file ->
                _state.update { it.copy(lastExportFile = file, statusMessage = "Exported ${file.name}") }
                viewModelScope.launch(Dispatchers.Main) {
                    AndroidIntegration.shareFile(context, file, "application/json", "Share JSON Backup")
                }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Export failed: ${err.message}") }
            }
        }
    }

    fun exportAndShareCsv(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val csv = repo.exportFullCsv()
                AndroidIntegration.writeExportText(
                    context,
                    "pepper-ledger-backup-${LocalDate.now()}.csv",
                    csv,
                )
            }.onSuccess { file ->
                _state.update { it.copy(lastExportFile = file, statusMessage = "Exported ${file.name}") }
                viewModelScope.launch(Dispatchers.Main) {
                    AndroidIntegration.shareFile(context, file, "text/csv", "Share CSV Backup")
                }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Export failed: ${err.message}") }
            }
        }
    }

    private fun refreshPlantsOnly() {
        viewModelScope.launch(Dispatchers.IO) {
            val s = _state.value
            val plants = repo.listPlants(s.generationFilter, s.zoneFilter, s.searchQuery)
            val selectedId = s.selectedPlantId?.takeIf { id -> plants.any { it.id == id } }
                ?: plants.firstOrNull()?.id
            _state.update { it.copy(plants = plants, selectedPlantId = selectedId) }
            if (selectedId != null) {
                reloadPlantDetails(selectedId)
            }
        }
    }

    fun loadDemoData() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.seedDemoDataIfEmpty()
            }.onSuccess {
                refreshAll()
                _state.update { it.copy(statusMessage = "Loaded demo data") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.clearAllData()
            }.onSuccess {
                _state.update {
                    it.copy(
                        selectedPlantId = null,
                        generationFilter = null,
                        zoneFilter = null,
                        searchQuery = "",
                        podPhenotypes = emptyList(),
                        careLogs = emptyList(),
                        harvestBatches = emptyList(),
                        statusMessage = "Cleared all data",
                    )
                }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun deletePlant(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.deletePlant(id)
            }.onSuccess {
                _state.update { it.copy(statusMessage = "Deleted plant") }
                refreshAll()
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun deletePodPhenotype(id: Long, plantId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.deletePodPhenotype(id)
            }.onSuccess {
                reloadPlantDetails(plantId)
                _state.update { it.copy(statusMessage = "Deleted pod observation") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun deleteSeedLot(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.deleteSeedLot(id)
            }.onSuccess {
                refreshAll()
                _state.update { it.copy(statusMessage = "Deleted seed lot") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun deleteCareLog(id: Long, plantId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.deleteCareLog(id)
            }.onSuccess {
                reloadPlantDetails(plantId)
                _state.update { it.copy(statusMessage = "Deleted care log") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun deleteHarvestBatch(id: Long, plantId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.deleteHarvestBatch(id)
            }.onSuccess {
                reloadPlantDetails(plantId)
                _state.update { it.copy(statusMessage = "Deleted harvest batch") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    fun deleteCrossEvent(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.deleteCrossEvent(id)
            }.onSuccess {
                refreshAll()
                _state.update { it.copy(statusMessage = "Deleted cross event") }
            }.onFailure { err ->
                _state.update { it.copy(statusMessage = "Error: ${err.message}") }
            }
        }
    }

    private fun refreshAll(preferredPlantId: Long? = null) {
        val s = _state.value
        val varieties = repo.listVarieties()
        val crosses = repo.listCrossEvents()
        val plants = repo.listPlants(s.generationFilter, s.zoneFilter, s.searchQuery)
        val seedLots = repo.listSeedLots()
        val germBatches = repo.listGerminationBatches(null)
        val selectedId = preferredPlantId
            ?: s.selectedPlantId?.takeIf { id -> plants.any { it.id == id } }
            ?: plants.firstOrNull()?.id

        _state.update {
            it.copy(
                isLoading = false,
                schemaVersion = repo.schemaVersion(),
                varieties = varieties,
                crossEvents = crosses,
                plants = plants,
                seedLots = seedLots,
                germinationBatches = germBatches,
                selectedPlantId = selectedId,
                podPhenotypes = if (selectedId == null) emptyList() else it.podPhenotypes,
                careLogs = if (selectedId == null) emptyList() else it.careLogs,
                harvestBatches = if (selectedId == null) emptyList() else it.harvestBatches,
            )
        }
        if (selectedId != null) {
            reloadPlantDetails(selectedId)
        }
    }

    private fun reloadPlantDetails(plantId: Long) {
        val pods = repo.listPodPhenotypes(plantId)
        val care = repo.listCareLogs(plantId)
        val harvest = repo.listHarvestBatches(plantId)
        _state.update {
            it.copy(
                podPhenotypes = pods,
                careLogs = care,
                harvestBatches = harvest,
            )
        }
    }
}
