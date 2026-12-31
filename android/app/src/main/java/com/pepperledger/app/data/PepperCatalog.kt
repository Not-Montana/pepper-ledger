package com.pepperledger.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class CatalogPepper(
    val name: String,
    val species: String,
    val origin: String,
    val heatShuMin: Long?,
    val heatShuMax: Long?,
    val daysToMaturity: Long?,
    val colorTransitions: String,
    val description: String,
    val wikiTitle: String?,
)

object PepperCatalog {
    @Volatile
    private var cachedList: List<CatalogPepper>? = null

    fun load(context: Context): List<CatalogPepper> {
        cachedList?.let { return it }
        synchronized(this) {
            cachedList?.let { return it }
            val json = context.assets.open("pepper_catalog.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(json)
            val list = buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        CatalogPepper(
                            name = obj.getString("name"),
                            species = obj.optString("species", "Capsicum annuum"),
                            origin = obj.optString("origin", ""),
                            heatShuMin = if (obj.isNull("heatShuMin")) null else obj.optLong("heatShuMin"),
                            heatShuMax = if (obj.isNull("heatShuMax")) null else obj.optLong("heatShuMax"),
                            daysToMaturity = if (obj.isNull("daysToMaturity")) null else obj.optLong("daysToMaturity"),
                            colorTransitions = obj.optString("colorTransitions", ""),
                            description = obj.optString("description", ""),
                            wikiTitle = if (obj.isNull("wikiTitle")) null else obj.optString("wikiTitle").takeIf { it.isNotBlank() },
                        ),
                    )
                }
            }
            cachedList = list
            return list
        }
    }

    fun search(context: Context, query: String): List<CatalogPepper> {
        val all = load(context)
        val trimmed = query.trim().lowercase(Locale.US)
        if (trimmed.isEmpty()) return all
        return all.filter {
            it.name.lowercase(Locale.US).contains(trimmed) ||
                it.species.lowercase(Locale.US).contains(trimmed) ||
                it.origin.lowercase(Locale.US).contains(trimmed)
        }
    }

    fun findByName(context: Context, name: String): CatalogPepper? {
        val target = name.trim().lowercase(Locale.US)
        if (target.isEmpty()) return null
        val all = load(context)
        return all.firstOrNull { it.name.lowercase(Locale.US) == target }
            ?: all.firstOrNull { target.contains(it.name.lowercase(Locale.US)) }
    }

    private fun imageDir(context: Context): File =
        File(context.filesDir, "variety_images").apply { mkdirs() }

    private fun imageSlug(name: String): String =
        name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')

    fun cachedImageFile(context: Context, varietyName: String): File? {
        val file = File(imageDir(context), "${imageSlug(varietyName)}.jpg")
        return if (file.exists() && file.length() > 0L) file else null
    }

    /**
     * Fetches a CC-licensed thumbnail from Wikipedia's free REST summary API
     * and caches it locally in filesDir/variety_images/ for offline reuse.
     */
    suspend fun getOrFetchWikiImage(context: Context, varietyName: String): File? = withContext(Dispatchers.IO) {
        cachedImageFile(context, varietyName)?.let { return@withContext it }

        val entry = findByName(context, varietyName) ?: return@withContext null
        val wikiTitle = entry.wikiTitle ?: return@withContext null

        val targetFile = File(imageDir(context), "${imageSlug(varietyName)}.jpg")
        val apiUrl = "https://en.wikipedia.org/api/rest_v1/page/summary/$wikiTitle"

        try {
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PepperLedger/1.0 (https://github.com/Not-Montana/pepper-ledger)")
            }
            val thumbUrl = try {
                if (conn.responseCode !in 200..299) return@withContext null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                json.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.isNotBlank() }
            } finally {
                conn.disconnect()
            } ?: return@withContext null

            val imgConn = (URL(thumbUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", "PepperLedger/1.0 (https://github.com/Not-Montana/pepper-ledger)")
            }
            try {
                if (imgConn.responseCode !in 200..299) return@withContext null
                imgConn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
                if (targetFile.length() > 0L) targetFile else {
                    targetFile.delete()
                    null
                }
            } finally {
                imgConn.disconnect()
            }
        } catch (_: Exception) {
            targetFile.delete()
            null
        }
    }
}
