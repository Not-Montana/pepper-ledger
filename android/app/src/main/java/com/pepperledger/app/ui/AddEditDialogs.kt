package com.pepperledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pepperledger.app.data.CatalogPepper
import com.pepperledger.app.data.PepperCatalog
import com.pepperledger.app.ui.theme.GrowEmerald
import com.pepperledger.app.ui.theme.HabaneroContainer
import com.pepperledger.app.ui.theme.HabaneroEmber
import com.pepperledger.app.ui.theme.HairlineBorder
import com.pepperledger.app.ui.theme.InkMuted
import com.pepperledger.app.ui.theme.InkPrimary
import com.pepperledger.app.ui.theme.MossCard
import java.text.NumberFormat
import java.util.Locale

private val PLANT_STAGES = listOf("Seedling", "Vegetative", "Flowering", "Fruiting", "Harvest")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlantDialog(
    onSave: (
        label: String,
        generation: String,
        potSize: String,
        zone: String,
        qrSlug: String,
        notes: String,
        status: String,
        catalogPepper: CatalogPepper?,
        customVarietyName: String,
        customSpecies: String,
        customShuMax: Long?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var varietyQuery by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var selectedCatalog by remember { mutableStateOf<CatalogPepper?>(null) }
    var useCustomVariety by remember { mutableStateOf(false) }
    var customSpecies by remember { mutableStateOf("Capsicum chinense") }
    var customShu by remember { mutableStateOf("") }

    var label by remember { mutableStateOf("") }
    var generation by remember { mutableStateOf("F1") }
    var status by remember { mutableStateOf("Seedling") }
    var potSize by remember { mutableStateOf("5 gal") }
    var zone by remember { mutableStateOf("Greenhouse A") }
    var qrSlug by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val matches = remember(varietyQuery) {
        PepperCatalog.search(context, varietyQuery).take(25)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Plant") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                ) {
                    OutlinedTextField(
                        value = varietyQuery,
                        onValueChange = { q ->
                            varietyQuery = q
                            selectedCatalog = null
                            useCustomVariety = false
                            expanded = true
                        },
                        label = { Text("Search Variety or Type Custom") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.heightIn(max = 260.dp),
                    ) {
                        if (varietyQuery.isNotBlank() && matches.none { it.name.equals(varietyQuery.trim(), ignoreCase = true) }) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = GrowEmerald) },
                                text = {
                                    Text(
                                        "Use custom variety: \"${varietyQuery.trim()}\"",
                                        color = GrowEmerald,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                },
                                onClick = {
                                    selectedCatalog = null
                                    useCustomVariety = true
                                    if (label.isBlank()) label = varietyQuery.trim()
                                    expanded = false
                                },
                            )
                            HorizontalDivider(color = HairlineBorder)
                        }
                        matches.forEach { pepper ->
                            val shuLabel = pepper.heatShuMax?.let {
                                NumberFormat.getIntegerInstance(Locale.US).format(it) + " SHU"
                            }
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(pepper.name, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                            if (shuLabel != null) {
                                                Text(
                                                    shuLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = HabaneroEmber,
                                                )
                                            }
                                        }
                                        Text(
                                            pepper.species,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted,
                                        )
                                    }
                                },
                                onClick = {
                                    selectedCatalog = pepper
                                    useCustomVariety = false
                                    varietyQuery = pepper.name
                                    label = pepper.name
                                    expanded = false
                                },
                            )
                        }
                    }
                }

                selectedCatalog?.let { cat ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HabaneroContainer,
                        border = BorderStroke(1.dp, HabaneroEmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalFireDepartment, null, tint = HabaneroEmber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${cat.species} • ${cat.heatShuMax?.let { NumberFormat.getIntegerInstance(Locale.US).format(it) + " SHU" } ?: "?"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD8CC),
                                )
                            }
                            if (cat.daysToMaturity != null || cat.origin.isNotBlank()) {
                                Text(
                                    text = listOfNotNull(
                                        cat.daysToMaturity?.let { "${it}d maturity" },
                                        cat.origin.takeIf { it.isNotBlank() },
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted,
                                )
                            }
                        }
                    }
                }

                if (useCustomVariety) {
                    OutlinedTextField(
                        customSpecies,
                        { customSpecies = it },
                        label = { Text("Custom Species") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        customShu,
                        { customShu = it },
                        label = { Text("Est. Max SHU (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(label, { label = it }, label = { Text("Plant Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Growth Stage", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PLANT_STAGES.forEach { stage ->
                        val active = status == stage
                        FilterChip(
                            selected = active,
                            onClick = { status = stage },
                            label = { Text(stage) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MossCard,
                                labelColor = InkMuted,
                                selectedContainerColor = GrowEmerald,
                                selectedLabelColor = Color(0xFF062016),
                            ),
                        )
                    }
                }

                OutlinedTextField(generation, { generation = it }, label = { Text("Generation (OP, F1–F8)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(potSize, { potSize = it }, label = { Text("Pot Size") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(zone, { zone = it }, label = { Text("Location Zone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(qrSlug, { qrSlug = it }, label = { Text("QR Slug (auto if blank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = label.isNotBlank() || varietyQuery.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
                onClick = {
                    val finalLabel = label.ifBlank { varietyQuery.trim() }
                    val customName = if (selectedCatalog == null && (useCustomVariety || varietyQuery.isNotBlank())) {
                        varietyQuery.trim()
                    } else {
                        ""
                    }
                    onSave(
                        finalLabel,
                        generation,
                        potSize,
                        zone,
                        qrSlug,
                        notes,
                        status,
                        selectedCatalog,
                        customName,
                        customSpecies,
                        customShu.replace(",", "").trim().toLongOrNull(),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddPhenotypeDialog(
    onSave: (colorTransitions: String, shape: String, heat: Long?, flavor: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var colors by remember { mutableStateOf("green -> orange -> red") }
    var shape by remember { mutableStateOf("") }
    var heat by remember { mutableStateOf("7") }
    var flavor by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Pod Phenotype") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(colors, { colors = it }, label = { Text("Color Transitions") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(shape, { shape = it }, label = { Text("Pod Shape") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(heat, { heat = it }, label = { Text("Heat (1–10)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(flavor, { flavor = it }, label = { Text("Flavor Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onSave(colors, shape, heat.toLongOrNull(), flavor) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddCareLogDialog(
    defaultZone: String,
    onSave: (logType: String, tempC: Double?, rh: Double?, ph: Double?, ec: Double?, mix: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var logType by remember { mutableStateOf("fertigation") }
    var temp by remember { mutableStateOf("") }
    var rh by remember { mutableStateOf("") }
    var ph by remember { mutableStateOf("") }
    var ec by remember { mutableStateOf("") }
    var mix by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Care / Environment ($defaultZone)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(logType, { logType = it }, label = { Text("Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(temp, { temp = it }, label = { Text("Temp °C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(rh, { rh = it }, label = { Text("Humidity %") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ph, { ph = it }, label = { Text("pH") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ec, { ec = it }, label = { Text("EC (mS/cm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(mix, { mix = it }, label = { Text("Nutrient Mix") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(logType, temp.toDoubleOrNull(), rh.toDoubleOrNull(), ph.toDoubleOrNull(), ec.toDoubleOrNull(), mix, notes)
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddSeedLotDialog(
    onSave: (lotCode: String, generation: String, isolation: String, count: Long, storage: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var lotCode by remember { mutableStateOf("") }
    var gen by remember { mutableStateOf("F2") }
    var isolation by remember { mutableStateOf("organza bag") }
    var count by remember { mutableStateOf("50") }
    var storage by remember { mutableStateOf("Cold Box A") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Seed Lot") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(lotCode, { lotCode = it }, label = { Text("Lot Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(gen, { gen = it }, label = { Text("Generation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(isolation, { isolation = it }, label = { Text("Isolation Method") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(count, { count = it }, label = { Text("Seed Count") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(storage, { storage = it }, label = { Text("Storage Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = lotCode.isNotBlank(),
                onClick = { onSave(lotCode, gen, isolation, count.toLongOrNull() ?: 0L, storage) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddHarvestDialog(
    onSave: (code: String, type: String, pods: Long, grams: Double, ingredients: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("fermented_sauce") }
    var pods by remember { mutableStateOf("10") }
    var grams by remember { mutableStateOf("150") }
    var ingredients by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Harvest / Sauce Batch") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(code, { code = it }, label = { Text("Batch Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(type, { type = it }, label = { Text("Type (harvest / fermented_sauce / powder)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pods, { pods = it }, label = { Text("Pod Count") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(grams, { grams = it }, label = { Text("Weight (g)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ingredients, { ingredients = it }, label = { Text("Ingredients") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Tasting Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = code.isNotBlank(),
                onClick = { onSave(code, type, pods.toLongOrNull() ?: 0L, grams.toDoubleOrNull() ?: 0.0, ingredients, notes) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddCrossDialog(
    onSave: (code: String, targetGen: String, blossomTag: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var targetGen by remember { mutableStateOf("F1") }
    var blossomTag by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Cross Event") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(code, { code = it }, label = { Text("Cross Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(targetGen, { targetGen = it }, label = { Text("Target Generation (F1–F8)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(blossomTag, { blossomTag = it }, label = { Text("Blossom Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Parentage / Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = code.isNotBlank(),
                onClick = { onSave(code, targetGen, blossomTag, notes) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
