package com.pepperledger.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhotoCamera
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pepperledger.app.ui.theme.GrowEmerald
import com.pepperledger.app.ui.theme.HabaneroEmber
import com.pepperledger.app.ui.theme.HairlineBorder
import com.pepperledger.app.ui.theme.InkMuted
import com.pepperledger.app.ui.theme.InkPrimary
import com.pepperledger.app.ui.theme.MossCard
import com.pepperledger.app.util.GeminiClient
import kotlinx.coroutines.launch
import uniffi.pepper_ffi.Plant
import uniffi.pepper_ffi.PodPhenotype
import uniffi.pepper_ffi.Variety
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun GeminiSettingsDialog(
    onSaved: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var apiKey by remember { mutableStateOf(GeminiClient.getApiKey(context)) }
    var model by remember { mutableStateOf(GeminiClient.getModel(context)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HabaneroEmber)
                Spacer(Modifier.width(8.dp))
                Text("AI Settings (Gemini)")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Paste your Google AI Studio API key. It is stored locally on this device only and never shared or committed. Tip: leave billing unlinked in AI Studio so the Free Tier can never charge you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Gemini API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Model", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GeminiClient.PRESET_MODELS.forEach { preset ->
                        val selected = model == preset
                        FilterChip(
                            selected = selected,
                            onClick = { model = preset },
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MossCard,
                                labelColor = InkMuted,
                                selectedContainerColor = HabaneroEmber,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Custom model name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
                onClick = {
                    GeminiClient.setApiKey(context, apiKey)
                    GeminiClient.setModel(context, model)
                    onSaved()
                },
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (apiKey.isNotBlank()) {
                    TextButton(
                        onClick = {
                            apiKey = ""
                            GeminiClient.setApiKey(context, "")
                        },
                    ) { Text("Clear") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
fun AskGeminiDialog(
    plant: Plant,
    variety: Variety?,
    phenotypes: List<PodPhenotype>,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val hasKey = remember { GeminiClient.getApiKey(context).isNotBlank() }
    val latestPhotoPath = remember(phenotypes) {
        phenotypes.flatMap { it.photoPaths }.lastOrNull()?.takeIf { File(it).exists() }
    }

    var question by remember { mutableStateOf("") }
    var includePhoto by remember { mutableStateOf(latestPhotoPath != null) }
    var isLoading by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun submit(promptOverride: String? = null) {
        val userPrompt = (promptOverride ?: question).trim()
        if (userPrompt.isEmpty()) return
        question = userPrompt

        val key = GeminiClient.getApiKey(context)
        if (key.isBlank()) {
            errorText = "No Gemini API key configured yet. Tap AI Settings to add your free Google AI Studio key."
            return
        }

        val daysGrown = runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(plant.plantedDate), LocalDate.now()).coerceAtLeast(0)
        }.getOrNull()

        val plantContext = buildString {
            appendLine("You are a concise, practical chili pepper growing and breeding assistant inside Pepper Ledger.")
            appendLine("Plant context:")
            appendLine("- Label: ${plant.label} (${plant.generation})")
            if (variety != null) {
                appendLine("- Variety: ${variety.name} (${variety.species})")
                if (variety.heatShuMin != null || variety.heatShuMax != null) {
                    appendLine("- Reported SHU: ${variety.heatShuMin ?: "?"}–${variety.heatShuMax ?: "?"}")
                }
                if (variety.daysToMaturity != null) {
                    appendLine("- Typical maturity: ${variety.daysToMaturity} days")
                }
            }
            appendLine("- Stage/Status: ${plant.status}")
            appendLine("- Pot size: ${plant.potSize} • Zone: ${plant.locationZone}")
            if (daysGrown != null) appendLine("- Age: $daysGrown days since planting (${plant.plantedDate})")
            if (plant.notes.isNotBlank()) appendLine("- Notes: ${plant.notes}")
            val latestPod = phenotypes.firstOrNull()
            if (latestPod != null) {
                appendLine("- Latest pod note: ${latestPod.colorTransitions} | ${latestPod.shape} | Heat ${latestPod.heatRating110 ?: "-"}/10")
            }
            appendLine()
            appendLine("User question: $userPrompt")
        }

        isLoading = true
        errorText = null
        answer = null
        val photoFile = if (includePhoto && latestPhotoPath != null) File(latestPhotoPath) else null

        scope.launch {
            try {
                answer = GeminiClient.ask(
                    apiKey = key,
                    model = GeminiClient.getModel(context),
                    prompt = plantContext,
                    imageFile = photoFile,
                )
            } catch (e: Exception) {
                errorText = e.message ?: "Request failed."
            } finally {
                isLoading = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HabaneroEmber)
                Text("Ask Gemini • ${plant.label}")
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
                                "Add a free Google AI Studio API key in AI Settings to enable Ask Gemini.",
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

                // Quick-tap prompt chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val suggestions = buildList {
                        if (latestPhotoPath != null) add("Analyze this pod photo for ripeness, shape, and any issues.")
                        add("Give concise care & watering tips for this stage.")
                        add("How should I isolate blossoms on this plant?")
                        add("Suggest a hot sauce recipe using this pepper.")
                    }
                    suggestions.forEach { s ->
                        val shortLabel = when {
                            s.startsWith("Analyze") -> "Analyze pod"
                            s.startsWith("Give") -> "Care tips"
                            s.startsWith("How") -> "Blossom isolation"
                            else -> "Sauce idea"
                        }
                        FilterChip(
                            selected = false,
                            enabled = !isLoading,
                            onClick = { submit(s) },
                            label = { Text(shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MossCard,
                                labelColor = InkPrimary,
                            ),
                        )
                    }
                }

                if (latestPhotoPath != null) {
                    FilterChip(
                        selected = includePhoto,
                        onClick = { includePhoto = !includePhoto },
                        leadingIcon = { Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (includePhoto) "Pod photo attached" else "Attach latest pod photo") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MossCard,
                            labelColor = InkMuted,
                            selectedContainerColor = GrowEmerald,
                            selectedLabelColor = Color(0xFF062016),
                        ),
                    )
                }

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Ask anything about this plant…") },
                    enabled = !isLoading,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = HabaneroEmber)
                        Text("Asking Gemini…", color = InkMuted)
                    }
                }

                errorText?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                answer?.let { resp ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MossCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Gemini (${GeminiClient.getModel(context)})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GrowEmerald,
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = resp,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading && question.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = HabaneroEmber),
                onClick = { submit() },
            ) {
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ask")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("Close")
            }
        },
    )
}
