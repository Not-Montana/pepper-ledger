package com.pepperledger.app.data

import android.content.Context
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
import uniffi.pepper_ffi.PepperDatabase
import uniffi.pepper_ffi.Plant
import uniffi.pepper_ffi.PodPhenotype
import uniffi.pepper_ffi.QrLabelItem
import uniffi.pepper_ffi.SeedLot
import uniffi.pepper_ffi.Variety
import uniffi.pepper_ffi.generateQrLabelSheetPdf
import java.io.File

class PepperRepository(context: Context) {
    private val dbPath = File(context.filesDir, "pepper_ledger.db").absolutePath
    private val db: PepperDatabase = PepperDatabase.open(dbPath)

    fun schemaVersion(): Long = db.schemaVersion()

    // Varieties
    fun listVarieties(): List<Variety> = db.listVarieties()
    fun createVariety(input: NewVariety): Variety = db.createVariety(input)
    fun updateVariety(item: Variety): Variety = db.updateVariety(item)
    fun deleteVariety(id: Long): Boolean = db.deleteVariety(id)

    // Cross events
    fun listCrossEvents(): List<CrossEvent> = db.listCrossEvents()
    fun createCrossEvent(input: NewCrossEvent): CrossEvent = db.createCrossEvent(input)
    fun updateCrossEvent(item: CrossEvent): CrossEvent = db.updateCrossEvent(item)
    fun deleteCrossEvent(id: Long): Boolean = db.deleteCrossEvent(id)

    // Plants
    fun listPlants(
        generationFilter: String? = null,
        zoneFilter: String? = null,
        searchQuery: String? = null,
    ): List<Plant> = db.listPlants(generationFilter, zoneFilter, searchQuery)

    fun getPlantByQrSlug(qrSlug: String): Plant? = db.getPlantByQrSlug(qrSlug)
    fun createPlant(input: NewPlant): Plant = db.createPlant(input)
    fun updatePlant(item: Plant): Plant = db.updatePlant(item)
    fun deletePlant(id: Long): Boolean = db.deletePlant(id)

    // Pod phenotypes
    fun listPodPhenotypes(plantId: Long? = null): List<PodPhenotype> =
        db.listPodPhenotypes(plantId)

    fun createPodPhenotype(input: NewPodPhenotype): PodPhenotype = db.createPodPhenotype(input)
    fun updatePodPhenotype(item: PodPhenotype): PodPhenotype = db.updatePodPhenotype(item)
    fun deletePodPhenotype(id: Long): Boolean = db.deletePodPhenotype(id)

    // Seed lots
    fun listSeedLots(): List<SeedLot> = db.listSeedLots()
    fun createSeedLot(input: NewSeedLot): SeedLot = db.createSeedLot(input)
    fun updateSeedLot(item: SeedLot): SeedLot = db.updateSeedLot(item)
    fun deleteSeedLot(id: Long): Boolean = db.deleteSeedLot(id)

    // Germination batches
    fun listGerminationBatches(seedLotId: Long? = null): List<GerminationBatch> =
        db.listGerminationBatches(seedLotId)

    fun createGerminationBatch(input: NewGerminationBatch): GerminationBatch =
        db.createGerminationBatch(input)

    fun updateGerminationBatch(item: GerminationBatch): GerminationBatch =
        db.updateGerminationBatch(item)

    fun deleteGerminationBatch(id: Long): Boolean = db.deleteGerminationBatch(id)

    // Care & environment logs
    fun listCareLogs(plantId: Long? = null): List<CareAndEnvironmentLog> =
        db.listCareLogs(plantId)

    fun createCareLog(input: NewCareAndEnvironmentLog): CareAndEnvironmentLog =
        db.createCareLog(input)

    fun updateCareLog(item: CareAndEnvironmentLog): CareAndEnvironmentLog =
        db.updateCareLog(item)

    fun deleteCareLog(id: Long): Boolean = db.deleteCareLog(id)

    // Harvest & sauce batches
    fun listHarvestBatches(plantId: Long? = null): List<HarvestAndSauceBatch> =
        db.listHarvestBatches(plantId)

    fun createHarvestBatch(input: NewHarvestAndSauceBatch): HarvestAndSauceBatch =
        db.createHarvestBatch(input)

    fun updateHarvestBatch(item: HarvestAndSauceBatch): HarvestAndSauceBatch =
        db.updateHarvestBatch(item)

    fun deleteHarvestBatch(id: Long): Boolean = db.deleteHarvestBatch(id)

    // PDF QR labels & exports
    fun buildQrLabelPdf(items: List<QrLabelItem>): ByteArray =
        generateQrLabelSheetPdf(items)

    fun exportJson(): String = db.exportJson()
    fun exportPlantsCsv(): String = db.exportPlantsCsv()
    fun exportFullCsv(): String = db.exportFullCsv()

    fun clearAllData() {
        listGerminationBatches().forEach { deleteGerminationBatch(it.id) }
        listPodPhenotypes().forEach { deletePodPhenotype(it.id) }
        listCareLogs().forEach { deleteCareLog(it.id) }
        listHarvestBatches().forEach { deleteHarvestBatch(it.id) }
        listSeedLots().forEach { deleteSeedLot(it.id) }
        listPlants().forEach { deletePlant(it.id) }
        listCrossEvents().forEach { deleteCrossEvent(it.id) }
        listVarieties().forEach { deleteVariety(it.id) }
    }

    fun seedDemoDataIfEmpty() {
        if (listVarieties().isNotEmpty() || listPlants().isNotEmpty()) return

        val srp = createVariety(
            NewVariety(
                name = "Sugar Rush Peach",
                species = "Capsicum baccatum",
                origin = "Wales",
                heatShuMin = 50_000,
                heatShuMax = 100_000,
                daysToMaturity = 95,
                description = "Sweet, crisp, fruity peach pods.",
            ),
        )
        val ghost = createVariety(
            NewVariety(
                name = "Bhut Jolokia Peach",
                species = "Capsicum chinense",
                origin = "Assam, India",
                heatShuMin = 800_000,
                heatShuMax = 1_040_000,
                daysToMaturity = 105,
                description = "Intense floral heat with blistered skin.",
            ),
        )
        val cross = createCrossEvent(
            NewCrossEvent(
                code = "SRP-x-BJP-2026-01",
                seedParentVarietyId = srp.id,
                pollenParentVarietyId = ghost.id,
                seedParentPlantId = null,
                pollenParentPlantId = null,
                targetGeneration = "F1",
                blossomTag = "YLW-12",
                crossDate = "2026-05-03",
                pollinationMethod = "hand-pollinated",
                fruitSet = true,
                notes = "Organza bagged blossom, good pod set.",
            ),
        )
        val plant1 = createPlant(
            NewPlant(
                varietyId = srp.id,
                crossEventId = cross.id,
                label = "Peach Phantom #1",
                generation = "F1",
                potSize = "5 gal",
                locationZone = "Greenhouse A",
                qrSlug = "PL-2026-F1-001",
                plantedDate = "2026-06-01",
                status = "fruiting",
                notes = "Strong lateral branching, early fruit set.",
            ),
        )
        createPlant(
            NewPlant(
                varietyId = ghost.id,
                crossEventId = null,
                label = "Bhut Mother #2",
                generation = "OP",
                potSize = "7 gal",
                locationZone = "Patio South",
                qrSlug = "PL-2026-OP-002",
                plantedDate = "2026-05-15",
                status = "active",
                notes = "Open-pollinated parent stock.",
            ),
        )
        createPodPhenotype(
            NewPodPhenotype(
                plantId = plant1.id,
                recordedDate = "2026-08-14",
                photoPaths = emptyList(),
                colorTransitions = "pale green -> ivory -> peach",
                shape = "elongated wrinkled",
                lengthMm = 64.0,
                widthMm = 23.5,
                wallThickness = "medium",
                heatRating110 = 8,
                flavorNotes = "tropical peach, citrus",
                aromaNotes = "floral, sweet",
            ),
        )
        val lot = createSeedLot(
            NewSeedLot(
                lotCode = "SL-PP-F2-2026A",
                varietyId = srp.id,
                crossEventId = cross.id,
                sourcePlantId = plant1.id,
                generation = "F2",
                harvestDate = "2026-08-22",
                isolationMethod = "organza bag",
                seedCount = 140,
                viabilityPct = 95.0,
                storageLocation = "Cold Box A",
                notes = "Dried 7 days on silica.",
            ),
        )
        createGerminationBatch(
            NewGerminationBatch(
                seedLotId = lot.id,
                batchCode = "GB-2026-01",
                method = "paper towel",
                startedDate = "2026-09-01",
                seedsSown = 12,
                seedsSprouted = 11,
                firstSproutDate = "2026-09-06",
                tempC = 28.0,
                notes = "Heat mat controlled at 28C.",
            ),
        )
        createCareLog(
            NewCareAndEnvironmentLog(
                plantId = plant1.id,
                locationZone = "Greenhouse A",
                loggedAt = "2026-08-15T08:00:00Z",
                logType = "fertigation",
                tempC = 26.2,
                humidityPct = 58.0,
                ph = 6.1,
                ecMs = 2.0,
                ppfd = 650.0,
                nutrientMix = "Masterblend 2:1:2 + CalMag",
                notes = "Zero blossom drop.",
            ),
        )
        createHarvestBatch(
            NewHarvestAndSauceBatch(
                batchCode = "HS-2026-001",
                harvestDate = "2026-08-25",
                batchType = "fermented_sauce",
                plantId = plant1.id,
                podCount = 18,
                weightGrams = 245.0,
                ingredients = "pods, white peach, garlic, 3% sea salt brine",
                fermentationDays = 14,
                finalPh = 3.45,
                bottlesYielded = 3,
                heatRating110 = 8,
                tastingNotes = "Bright, fruity upfront, long warming heat.",
            ),
        )
    }
}
