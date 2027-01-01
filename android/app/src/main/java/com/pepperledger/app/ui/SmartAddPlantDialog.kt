package com.pepperledger.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.pepperledger.app.data.CatalogPepper
import com.pepperledger.app.ui.theme.GrowEmerald
import com.pepperledger.app.ui.theme.HabaneroEmber
import com.pepperledger.app.ui.theme.HairlineBorder
import com.pepperledger.app.ui.theme.InkMuted
import com.pepperledger.app.ui.theme.InkPrimary
import com.pepperledger.app.ui.theme.MossCard
import com.pepperledger.app.util.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private val SMART_STAGES = listOf("Seedling", "Vegetative", "Flowering", "Fruiting", "Harvest")

@Composable
fun SmartAddPlantDialog(
    onSave: (
        label: String,
        generation: String,
        potSize: String,
        zone: String,
        notes: String,
        status: String,
        variety: CatalogPepper,
    ) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasKey = remember { GeminiClient.getApiKey(context).isNotBlank() }

    var inputNote by remember { mutableStateOf("") }
    var imageFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var isExtracting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Extracted editable fields (null = input step, true = review step)
    var showReview by remember { mutableStateOf(false) }
    var varietyName by remember { mutableStateOf("") }
    var species by remember { mutableStateOf("Capsicum chinense") }
    var origin by remember { mutableStateOf("") }
    var shuMin by remember { mutableStateOf("") }
    var shuMax by remember { mutableStateOf("") }
    var daysToMaturity by remember { mutableStateOf("") }
    var colorTransitions by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var generation by remember { mutableStateOf("OP") }
    var status by remember { mutableStateOf("Seedling") }
    var potSize by remember { mutableStateOf("3 in starter") }
    var zone by remember { mutableStateOf("Grow Tent") }
    var notes by remember { mutableStateOf("") }

    fun createTempScanFile(): File {
        val dir = File(context.cacheDir, "ai_scans").apply { mkdirs() }
        return File(dir, "packet_${System.currentTimeMillis()}.jpg")
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success && pendingCameraFile?.exists() == true) {
            imageFile = pendingCameraFile
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val dest = createTempScanFile()
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { output -> input.copyTo(output) }
                    }
                    if (dest.exists() && dest.length() > 0L) {
                        withContext(Dispatchers.Main) { imageFile = dest }
                    }
                }
            }
        }
    }

    fun launchCamera() {
        val file = createTempScanFile()
        pendingCameraFile = file
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraLauncher.launch(uri)
    }

    fun extractWithGemini() {
        val key = GeminiClient.getApiKey(context)
        if (key.isBlank()) {
            errorText = "Add a Gemini API key in AI Settings first."
            return
        }
        isExtracting = true
        errorText = null

        val prompt = buildString {
            appendLine("Read the attached chili pepper seed packet/tag image (if provided) and the user's note (if provided).")
            appendLine("Return ONLY a valid JSON object with these exact keys (use null for unknown numbers, empty string for unknown text):")
            appendLine("""
                {
                  "name": "cultivar or variety name",
                  "species": "Capsicum annuum | Capsicum chinense | Capsicum baccatum | Capsicum frutescens | Capsicum pubescens",
                  "origin": "country or region",
                  "heatShuMin": 0,
                  "heatShuMax": 0,
                  "daysToMaturity": 0,
                  "colorTransitions": "e.g. green -> orange -> red",
                  "description": "brief 1-sentence flavor/pod description",
                  "label": "short plant label",
                  "generation": "OP or F1..F8",
                  "status": "Seedling | Vegetative | Flowering | Fruiting | Harvest",
                  "potSize": "e.g. 3 in starter or 5 gal",
                  "zone": "e.g. Grow Tent or Outdoor",
                  "notes": "any planting details mentioned by user"
                }
            """.trimIndent())
            if (inputNote.isNotBlank()) {
                appendLine()
                appendLine("User note: $inputNote")
            }
            appendLine()
            appendLine("If the user says they just planted seeds, set status to Seedling.")
            appendLine("Fill in typical reported SHU range, species, origin, daysToMaturity, and colorTransitions from your knowledge when not printed on the packet.")
        }

        scope.launch {
            try {
                val raw = GeminiClient.ask(
                    apiKey = key,
                    model = GeminiClient.getModel(context),
                    prompt = prompt,
                    imageFile = imageFile,
                    jsonMode = true,
                )
                val cleaned = raw.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                val json = JSONObject(cleaned)

                varietyName = json.optString("name", "").trim()
                species = json.optString("species", "Capsicum chinense").ifBlank { "Capsicum chinense" }
                origin = json.optString("origin", "")
                shuMin = if (json.isNull("heatShuMin")) "" else json.optLong("heatShuMin").toString()
                shuMax = if (json.isNull("heatShuMax")) "" else json.optLong("heatShuMax").toString()
                daysToMaturity = if (json.isNull("daysToMaturity")) "" else json.optLong("daysToMaturity").toString()
                colorTransitions = json.optString("colorTransitions", "")
                description = json.optString("description", "")
                label = json.optString("label", varietyName).ifBlank { varietyName }
                generation = json.optString("generation", "OP").ifBlank { "OP" }
                val rawStatus = json.optString("status", "Seedling")
                status = SMART_STAGES.firstOrNull { it.equals(rawStatus, ignoreCase = true) } ?: "Seedling"
                potSize = json.optString("potSize", "3 in starter").ifBlank { "3 in starter" }
                zone = json.optString("zone", "Grow Tent").ifBlank { "Grow Tent" }
                notes = json.optString("notes", inputNote).ifBlank { inputNote }
                showReview = true
            } catch (e: Exception) {
                errorText = e.message ?: "Could not extract details."
            } finally {
                isExtracting = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isExtracting) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HabaneroEmber)
                Spacer(Modifier.width(8.dp))
                Text(if (showReview) "Review Smart Entry" else "Smart Add (Scan Packet)")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!hasKey) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MossCard,
                        border = BorderStroke(1.dp, HabaneroEmber.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                "Add your free Google AI Studio API key in AI Settings to scan seed packets or auto-create plants.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                            )
                            OutlinedButton(
                                onClick = onOpenSettings,
                                border = BorderStroke(1.dp, HabaneroEmber),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = HabaneroEmber),
                            ) {
                                Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open AI Settings")
                            }
                        }
                    }
                }

                if (!showReview) {
                    Text(
                        text = "Snap a seed pouch photo, pick one from your gallery, or just type what you planted — Gemini will fill in the details for you to review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { launchCamera() },
                            border = BorderStroke(1.dp, HabaneroEmber.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HabaneroEmber),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Camera")
                        }
                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            border = BorderStroke(1.dp, GrowEmerald.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GrowEmerald),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }

                    imageFile?.let { file ->
                        AsyncImage(
                            model = file,
                            contentDescription = "Seed packet photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }

                    OutlinedTextField(
                        value = inputNote,
                        onValueChange = { inputNote = it },
                        label = { Text("Note (e.g. Planted 4 seeds in Tent A)") },
                        minLines = 2,
                        enabled = !isExtracting,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (isExtracting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = HabaneroEmber)
                            Text("Reading details with Gemini…", color = InkMuted)
                        }
                    }

                    errorText?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    OutlinedTextField(varietyName, { varietyName = it }, label = { Text("Variety Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(label, { label = it }, label = { Text("Plant Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(species, { species = it }, label = { Text("Species") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(shuMin, { shuMin = it }, label = { Text("SHU Min") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(shuMax, { shuMax = it }, label = { Text("SHU Max") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(daysToMaturity, { daysToMaturity = it }, label = { Text("Maturity (d)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(generation, { generation = it }, label = { Text("Generation") }, singleLine = true, modifier = Modifier.weight(1f))
                    }

                    Text("Growth Stage", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SMART_STAGES.forEach { stage ->
                            FilterChip(
                                selected = status == stage,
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

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(potSize, { potSize = it }, label = { Text("Pot Size") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(zone, { zone = it }, label = { Text("Zone") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(colorTransitions, { colorTransitions = it }, label = { Text("Color Transitions") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(origin, { origin = it }, label = { Text("Origin") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            if (!showReview) {
                Button(
                    enabled = !isExtracting && (imageFile != null || inputNote.isNotBlank()),
                    colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
                    onClick = { extractWithGemini() },
                ) {
                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Extract")
                }
            } else {
                Button(
                    enabled = varietyName.isNotBlank() || label.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = GrowEmerald),
                    onClick = {
                        val finalVariety = varietyName.ifBlank { label.trim() }
                        val finalLabel = label.ifBlank { finalVariety }
                        onSave(
                            finalLabel,
                            generation.ifBlank { "OP" },
                            potSize.ifBlank { "3 in starter" },
                            zone.ifBlank { "Grow Tent" },
                            notes,
                            status,
                            CatalogPepper(
                                name = finalVariety,
                                species = species.ifBlank { "Capsicum chinense" },
                                origin = origin,
                                heatShuMin = shuMin.replace(",", "").trim().toLongOrNull(),
                                heatShuMax = shuMax.replace(",", "").trim().toLongOrNull(),
                                daysToMaturity = daysToMaturity.trim().toLongOrNull(),
                                colorTransitions = colorTransitions,
                                description = description,
                                wikiTitle = null,
                            ),
                        )
                    },
                ) { Text("Save Plant", color = Color(0xFF062016)) }
            }
        },
        dismissButton = {
            if (showReview) {
                TextButton(onClick = { showReview = false }) { Text("Back") }
            } else {
                TextButton(onClick = onDismiss, enabled = !isExtracting) { Text("Cancel") }
            }
        },
    )
}
