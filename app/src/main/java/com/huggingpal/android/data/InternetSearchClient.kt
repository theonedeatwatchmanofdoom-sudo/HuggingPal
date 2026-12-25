package com.huggingpal.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** Limited public instant-answer search. Search is opt-in and activated only by /search or /web. */
class InternetSearchClient {
    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

    suspend fun search(query: String): String = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Enter a search query." }
        require(query.length <= 250) { "Keep search queries under 250 characters." }
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
        val request = Request.Builder().url(url).header("User-Agent", "HuggingPal-Android/0.1").get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("Internet search failed (${response.code}).")
            val root = JSONObject(response.body?.string().orEmpty())
            val output = StringBuilder("Search query: ").append(query).append("\n")
            root.optString("AbstractText").takeIf(String::isNotBlank)?.let {
                output.append("Summary: ").append(it).append("\nSource: ").append(root.optString("AbstractURL")).append("\n\n")
            }
            val related = root.optJSONArray("RelatedTopics") ?: JSONArray()
            var added = 0
            for (i in 0 until related.length()) {
                if (added >= 8) break
                val item = related.optJSONObject(i) ?: continue
                val text = item.optString("Text")
                val firstUrl = item.optString("FirstURL")
                if (text.isNotBlank()) {
                    output.append("- ").append(text).append(" (").append(firstUrl).append(")\n")
                    added++
                }
            }
            if (output.length < 60) output.append("No instant-answer summary was returned. Try a more specific /search query.")
            output.toString().take(12000)
        }
    }
}
