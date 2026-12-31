package com.pepperledger.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AddPlantDialog(
    onSave: (label: String, generation: String, potSize: String, zone: String, qrSlug: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var generation by remember { mutableStateOf("F1") }
    var potSize by remember { mutableStateOf("5 gal") }
    var zone by remember { mutableStateOf("Greenhouse A") }
    var qrSlug by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Plant") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(label, { label = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(generation, { generation = it }, label = { Text("Generation (OP, F1–F8)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(potSize, { potSize = it }, label = { Text("Pot Size") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(zone, { zone = it }, label = { Text("Location Zone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(qrSlug, { qrSlug = it }, label = { Text("QR Slug (auto if blank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = label.isNotBlank(),
                onClick = { onSave(label, generation, potSize, zone, qrSlug, notes) },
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
