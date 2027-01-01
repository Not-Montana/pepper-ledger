package com.pepperledger.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {
    private const val PREFS_NAME = "pepper_ledger_ai"
    private const val KEY_API_KEY = "gemini_api_key"
    private const val KEY_MODEL = "gemini_model"

    const val DEFAULT_MODEL = "gemini-4-hydrogen"
    val PRESET_MODELS = listOf(
        "gemini-4-hydrogen",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getApiKey(context: Context): String =
        prefs(context).getString(KEY_API_KEY, "")?.trim().orEmpty()

    fun setApiKey(context: Context, apiKey: String) {
        prefs(context).edit().putString(KEY_API_KEY, apiKey.trim()).apply()
    }

    fun getModel(context: Context): String =
        prefs(context).getString(KEY_MODEL, DEFAULT_MODEL)?.trim().takeUnless { it.isNullOrEmpty() }
            ?: DEFAULT_MODEL

    fun setModel(context: Context, model: String) {
        prefs(context).edit().putString(KEY_MODEL, model.trim().ifBlank { DEFAULT_MODEL }).apply()
    }

    suspend fun ask(
        apiKey: String,
        model: String,
        prompt: String,
        imageFile: File? = null,
        jsonMode: Boolean = false,
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw IllegalStateException("Add your Gemini API key in AI Settings first.")
        }
        val cleanModel = model.trim().ifBlank { DEFAULT_MODEL }
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"

        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
            if (imageFile != null && imageFile.exists()) {
                val base64Jpeg = encodeResizedJpeg(imageFile)
                if (base64Jpeg != null) {
                    put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject()
                                .put("mime_type", "image/jpeg")
                                .put("data", base64Jpeg),
                        ),
                    )
                }
            }
        }

        val payload = JSONObject().put(
            "contents",
            JSONArray().put(JSONObject().put("parts", parts)),
        ).apply {
            if (jsonMode) {
                put(
                    "generationConfig",
                    JSONObject().put("responseMimeType", "application/json"),
                )
            }
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 45_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", cleanKey)
        }

        try {
            conn.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val apiMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(apiMsg?.takeIf { it.isNotBlank() } ?: "Gemini API error (HTTP $code)")
            }

            val json = JSONObject(body)
            val candidates = json.optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini returned no candidates.")
            if (candidates.length() == 0) {
                throw IllegalStateException("Gemini returned an empty response.")
            }
            val respParts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw IllegalStateException("Gemini response missing content.")

            val text = buildString {
                for (i in 0 until respParts.length()) {
                    val partText = respParts.getJSONObject(i).optString("text", "")
                    if (partText.isNotBlank()) {
                        if (isNotEmpty()) append("\n\n")
                        append(partText)
                    }
                }
            }.trim()

            if (text.isEmpty()) {
                throw IllegalStateException("Gemini returned no text output.")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Downscales photos to <= 1024px max dimension before base64 encoding
     * so mobile uploads stay fast and lightweight.
     */
    private fun encodeResizedJpeg(file: File, maxDim: Int = 1024): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat())
        val finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }
        val out = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (finalBitmap !== decoded) decoded.recycle()
        finalBitmap.recycle()
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}
