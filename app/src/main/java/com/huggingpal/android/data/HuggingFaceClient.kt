package com.huggingpal.android.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.Duration
import java.time.Instant
import java.util.Locale
import java.util.concurrent.TimeUnit

 data class HubFile(val name: String, val sizeBytes: Long, val isGguf: Boolean)
 data class HubModel(
    val id: String,
    val downloads: Long,
    val likes: Long,
    val updatedAt: Instant?,
    val createdAt: Instant?,
    val isPrivate: Boolean,
    val gated: String,
    val usedStorageBytes: Long,
    val tags: List<String>,
    val files: List<HubFile>,
    val author: String = "",
    val pipelineTag: String = "",
    val license: String = "",
    val libraryName: String = ""
) {
    val ggufFiles: List<HubFile> get() = files.filter { it.isGguf }
    val exactGgufFileSizeAvailable: Boolean get() = ggufFiles.any { it.sizeBytes > 0L }
    val estimatedGgufBytes: Long get() = ggufFiles.map { it.sizeBytes }.filter { it > 0L }.minOrNull() ?: usedStorageBytes
}

enum class HubSort(val label: String, val apiSort: String?, val direction: Int) {
    RELEVANT("Most relevant", null, -1),
    MOST_DOWNLOADED("Most downloads", "downloads", -1),
    LEAST_DOWNLOADED("Least downloads", "downloads", 1),
    MOST_LIKED("Most liked", "likes", -1),
    RECENTLY_UPDATED("Recently updated", "last_modified", -1),
    NEWEST("Newest", "created_at", -1),
    SMALLEST("Least storage", null, 1)
}

class HubAccessException(message: String) : Exception(message)

class HuggingFaceClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun searchModels(query: String, sort: HubSort, token: String, limit: Int = 100): List<HubModel> = withContext(Dispatchers.IO) {
        // Fetch a manageable result page, then hydrate file metadata in parallel.
        // list_models exposes filenames but not reliable GGUF file sizes; model_info
        // with files_metadata=true supplies the actual per-file byte counts.
        val params = mutableListOf("limit=${limit.coerceIn(1, 500)}", "expand[]=createdAt", "expand[]=lastModified", "expand[]=downloads", "expand[]=gated", "expand[]=siblings")
        if (query.isNotBlank()) params += "search=${enc(query)}"
        if (sort.apiSort != null) {
            params += "sort=${enc(sort.apiSort)}"
            params += "direction=${sort.direction}"
        }
        val json = getJson("https://huggingface.co/api/models?${params.joinToString("&")}", token)
        val result = ArrayList<HubModel>()
        for (i in 0 until json.length()) {
            val obj = json.optJSONObject(i) ?: continue
            parseModel(obj)?.let(result::add)
        }
        val semaphore = Semaphore(permits = 5)
        val hydrated = coroutineScope {
            result.map { summary ->
                async {
                    semaphore.withPermit {
                        runCatching { modelInfo(summary.id, token) }.getOrDefault(summary)
                    }
                }
            }.awaitAll()
        }
        when (sort) {
            HubSort.NEWEST -> hydrated.sortedByDescending { it.createdAt ?: it.updatedAt }
            HubSort.SMALLEST -> hydrated.sortedBy { it.estimatedGgufBytes.takeIf { s -> s > 0 } ?: Long.MAX_VALUE }
            else -> hydrated
        }
    }

    suspend fun modelInfo(repoId: String, token: String): HubModel = withContext(Dispatchers.IO) {
        val safeRepo = repoId.split('/').joinToString("/") { Uri.encode(it) }
        val obj = getObject("https://huggingface.co/api/models/$safeRepo?files_metadata=true", token)
        parseModel(obj) ?: throw HubAccessException("Hugging Face did not return model metadata for $repoId.")
    }

    /**
     * Resolve Hugging Face's authenticated redirect first, then hand only the final
     * HTTPS URL to DownloadManager. Never forward a bearer token to a CDN redirect.
     */
    suspend fun enqueueDownload(context: Context, model: HubModel, file: HubFile, token: String): Long = withContext(Dispatchers.IO) {
        val path = model.id.split('/').joinToString("/") { Uri.encode(it) }
        val filePath = file.name.split('/').joinToString("/") { Uri.encode(it) }
        val hubUrl = "https://huggingface.co/$path/resolve/main/$filePath?download=true"
        val probe = Request.Builder()
            .url(hubUrl)
            .header("Range", "bytes=0-0")
            .apply { if (token.isNotBlank()) header("Authorization", "Bearer $token") }
            .get()
            .build()

        val resolvedUrl = client.newCall(probe).execute().use { response ->
            if (response.code == 401 || response.code == 403) {
                throw HubAccessException("Hugging Face denied this download. Check your token and confirm your account has access to this private or gated model.")
            }
            if (!response.isSuccessful) {
                throw HubAccessException("Hugging Face could not prepare this download (${response.code}).")
            }
            val finalUrl = response.request.url
            if (!finalUrl.isHttps) throw HubAccessException("The model download redirected to a non-HTTPS address and was stopped.")
            finalUrl.toString()
        }

        val request = DownloadManager.Request(Uri.parse(resolvedUrl))
            .setTitle(file.name.substringAfterLast('/'))
            .setDescription("Downloading ${model.id}")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, safeFileName(model.id + "_" + file.name))
        // Deliberately do not attach the Hugging Face token here: this URL may point to a CDN.
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
    }

    private fun getJson(url: String, token: String): JSONArray {
        val request = Request.Builder().url(url).apply { if (token.isNotBlank()) header("Authorization", "Bearer $token") }.get().build()
        client.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) throw HubAccessException("Hugging Face denied access. Check your token or request access to this gated model on Hugging Face.")
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(responseBody).optString("error") }.getOrNull().orEmpty().ifBlank { responseBody.take(240) }
                throw HubAccessException("Hugging Face search failed (${response.code}): ${detail.ifBlank { "No details returned by the server." }}")
            }
            return JSONArray(responseBody)
        }
    }

    private fun getObject(url: String, token: String): JSONObject {
        val request = Request.Builder().url(url).apply { if (token.isNotBlank()) header("Authorization", "Bearer $token") }.get().build()
        client.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) throw HubAccessException("This model is private or gated. Sign in with an account that has access, then use a read-scoped token.")
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(responseBody).optString("error") }.getOrNull().orEmpty().ifBlank { responseBody.take(240) }
                throw HubAccessException("Could not read model details (${response.code}): ${detail.ifBlank { "No details returned by the server." }}")
            }
            return JSONObject(responseBody)
        }
    }

    private fun parseModel(obj: JSONObject): HubModel? {
        val id = obj.optString("id").ifBlank { obj.optString("modelId") }
        if (id.isBlank()) return null
        val siblings = obj.optJSONArray("siblings") ?: JSONArray()
        val files = mutableListOf<HubFile>()
        for (i in 0 until siblings.length()) {
            val sibling = siblings.optJSONObject(i) ?: continue
            val name = sibling.optString("rfilename").ifBlank { sibling.optString("path") }
            if (name.isBlank()) continue
            val lfs = sibling.optJSONObject("lfs")
            val size = sibling.optLong("size", 0L).takeIf { it > 0L } ?: (lfs?.optLong("size", 0L) ?: 0L)
            files += HubFile(name, size, name.endsWith(".gguf", ignoreCase = true))
        }
        val tagsJson = obj.optJSONArray("tags") ?: JSONArray()
        val tags = (0 until tagsJson.length()).mapNotNull { tagsJson.optString(it).takeIf(String::isNotBlank) }
        return HubModel(
            id = id,
            downloads = obj.optLong("downloads"),
            likes = obj.optLong("likes"),
            updatedAt = parseInstant(obj.optString("lastModified")),
            createdAt = parseInstant(obj.optString("createdAt")),
            isPrivate = obj.optBoolean("private", false),
            gated = when (val g = obj.opt("gated")) { is Boolean -> if (g) "gated" else "public"; is String -> g; else -> "unknown" },
            usedStorageBytes = obj.optLong("usedStorage", 0L).coerceAtLeast(0L),
            tags = tags,
            files = files,
            author = obj.optString("author").ifBlank { id.substringBefore('/').takeIf { '/' in id }.orEmpty() },
            pipelineTag = obj.optString("pipeline_tag"),
            license = tags.firstOrNull { it.startsWith("license:") }?.removePrefix("license:").orEmpty(),
            libraryName = obj.optString("library_name")
        )
    }

    private fun parseInstant(value: String?): Instant? = try { if (value.isNullOrBlank()) null else Instant.parse(value) } catch (_: Exception) { null }
    private fun enc(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())
    private fun safeFileName(value: String) = (Integer.toHexString(value.hashCode()) + "_" + value.substringAfterLast('/')).replace(Regex("[^A-Za-z0-9._-]"), "_")
}

fun relativeAge(instant: Instant?): String {
    if (instant == null) return "Date unavailable"
    val seconds = Duration.between(instant, Instant.now()).seconds.coerceAtLeast(0)
    return when {
        seconds < 60 -> "just now"
        seconds < 3600 -> "${seconds / 60} min ago"
        seconds < 86400 -> "${seconds / 3600} hours ago"
        seconds < 604800 -> "${seconds / 86400} days ago"
        seconds < 2_592_000 -> "${seconds / 604800} weeks ago"
        seconds < 31_536_000 -> "${seconds / 2_592_000} months ago"
        else -> "${seconds / 31_536_000} years ago"
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "Size unavailable"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024 && index < units.lastIndex) { value /= 1024; index++ }
    return String.format(Locale.US, "%.1f %s", value, units[index])
}
