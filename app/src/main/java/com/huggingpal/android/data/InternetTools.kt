package com.huggingpal.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import java.net.Inet6Address
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * A small, explicit web-page reader for the user's /fetch command.
 * It only reads HTTPS pages, blocks private/local destinations and redirects,
 * and caps the response size. This is not a general-purpose browser.
 */
class InternetTools {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        // Validate the actual addresses OkHttp will connect to, not just a prior DNS lookup.
        .dns(object : okhttp3.Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val resolved = try { InetAddress.getAllByName(hostname).toList() }
                catch (_: Exception) { throw UnknownHostException("The page host could not be resolved.") }
                if (resolved.isEmpty() || resolved.any(::isNonPublicAddress)) {
                    throw UnknownHostException("The page host resolves to a private or reserved network address.")
                }
                return resolved
            }
        })
        .build()

    suspend fun fetchText(rawUrl: String): String = withContext(Dispatchers.IO) {
        require(rawUrl.length <= 2048) { "The URL is too long." }
        val initial = rawUrl.trim().toHttpUrlOrNull()?.takeIf { it.scheme == "https" }
            ?: throw IllegalArgumentException("Enter a valid HTTPS URL after /fetch.")
        var current = initial
        repeat(MAX_REDIRECTS + 1) { redirectIndex ->
            validatePublicHttps(current)
            val request = Request.Builder()
                .url(current)
                .header("User-Agent", "HuggingPal-Android/0.1 (+https page reader)")
                .header("Accept", "text/html,text/plain,application/xhtml+xml;q=0.9,*/*;q=0.1")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code in REDIRECT_CODES) {
                    if (redirectIndex >= MAX_REDIRECTS) throw IllegalStateException("The page redirected too many times.")
                    val location = response.header("Location") ?: throw IllegalStateException("The page returned a redirect without a destination.")
                    current = current.resolve(location) ?: throw IllegalStateException("The page returned an invalid redirect URL.")
                    validatePublicHttps(current)
                    return@use
                }
                if (!response.isSuccessful) throw IllegalStateException("Could not fetch the page (${response.code}).")
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (!(contentType.contains("text/html") || contentType.contains("text/plain") || contentType.contains("application/xhtml+xml"))) {
                    throw IllegalStateException("That URL did not return a readable HTML or text page.")
                }
                val declaredLength = response.body?.contentLength() ?: -1L
                if (declaredLength > MAX_BYTES) throw IllegalStateException("The page is larger than HuggingPal's 500 KB reading limit.")
                val body = response.body ?: throw IllegalStateException("The page returned an empty response.")
                val bytes = body.byteStream().use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BYTES) throw IllegalStateException("The page exceeded HuggingPal's 500 KB reading limit.")
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
                val charset = response.body?.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
                val raw = String(bytes, charset)
                return@withContext if (contentType.contains("text/plain")) raw.take(MAX_TEXT_CHARS)
                else htmlToText(raw).take(MAX_TEXT_CHARS)
            }
        }
        throw IllegalStateException("The page could not be fetched.")
    }

    private fun validatePublicHttps(url: HttpUrl) {
        if (url.scheme != "https") throw IllegalArgumentException("Only HTTPS pages can be fetched.")
        val host = url.host.lowercase()
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") ||
            host.endsWith(".internal") || host.endsWith(".lan") || host.endsWith(".home") ||
            host.endsWith(".test") || host.endsWith(".invalid")) {
            throw IllegalArgumentException("Local and private network addresses cannot be fetched.")
        }
        val addresses = try { InetAddress.getAllByName(host) }
        catch (_: Exception) { throw IllegalArgumentException("The page host could not be resolved.") }
        if (addresses.isEmpty() || addresses.any(::isNonPublicAddress)) {
            throw IllegalArgumentException("The page host resolves to a private or reserved network address and was blocked.")
        }
    }

    private fun isNonPublicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
            address.isSiteLocalAddress || address.isMulticastAddress) return true
        val bytes = address.address.map { it.toInt() and 0xff }
        return if (address is Inet6Address) {
            // Permit only global-unicast IPv6 (2000::/3), excluding reserved ranges.
            (bytes[0] and 0xe0) != 0x20 ||
                (bytes[0] == 0x20 && bytes[1] == 0x01 && bytes[2] == 0x0d && bytes[3] == 0xb8)
        } else {
            val a = bytes[0]; val b = bytes[1]
            a == 0 || a == 10 || a == 127 || a >= 224 ||
                (a == 100 && b in 64..127) ||
                (a == 169 && b == 254) ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168) ||
                (a == 192 && b == 0) ||
                (a == 198 && b in 18..19) ||
                (a == 198 && b == 51) ||
                (a == 203 && b == 0)
        }
    }

    private fun htmlToText(html: String): String {
        val withoutActive = html
            .replace(Regex("(?is)<(script|style|svg|noscript|iframe|form)[^>]*>.*?</\\1>"), " ")
            .replace(Regex("(?is)<!--.*?-->"), " ")
            .replace(Regex("(?i)<(br|/p|/div|/li|/h[1-6]|/tr|/section|/article)[^>]*>"), "\n")
            .replace(Regex("(?is)<[^>]+>"), " ")
        return decodeEntities(withoutActive)
            .replace("\\r", "")
            .replace(Regex("[\\t ]+"), " ")
            .replace(Regex(" *\\n *"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun decodeEntities(value: String): String = value
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&lt;", "<", ignoreCase = true)
        .replace("&gt;", ">", ignoreCase = true)
        .replace("&quot;", "\"", ignoreCase = true)
        .replace("&#39;", "'", ignoreCase = true)
        .replace("&apos;", "'", ignoreCase = true)

    companion object {
        private const val MAX_REDIRECTS = 4
        private const val MAX_BYTES = 500 * 1024
        private const val MAX_TEXT_CHARS = 24000
        private val REDIRECT_CODES = setOf(300, 301, 302, 303, 307, 308)
    }
}
