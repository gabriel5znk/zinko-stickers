package com.stickerforge.app.domain

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import java.util.regex.Pattern

data class FacebookMediaResult(
    val file: File,
    val username: String?,
    val title: String?,
    val isVideo: Boolean,
    val isPhotoCollection: Boolean
)

object FacebookMediaResolver {

    private const val MAX_DOWNLOAD_SIZE_BYTES = 50 * 1024 * 1024 // 50 MB
    private const val CONNECT_TIMEOUT_MS = 15000
    private const val READ_TIMEOUT_MS = 30000
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    private const val FB_CRAWLER_USER_AGENT =
        "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"

    fun isFacebookUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase()
        val hasScheme = trimmed.startsWith("http://") || trimmed.startsWith("https://")
        if (!hasScheme) return false
        return trimmed.contains("facebook.com/") ||
            trimmed.contains("fb.watch/") ||
            trimmed.contains("fb.com/")
    }

    fun resolveAndDownload(context: Context, inputUrl: String): FacebookMediaResult {
        val trimmed = inputUrl.trim()
        DiagnosticLogger.log("FacebookResolver", "resolveAndDownload iniciado para: $trimmed")

        if (!isFacebookUrl(trimmed)) {
            throw IllegalArgumentException("La URL proporcionada no parece ser un enlace valido de Facebook.")
        }

        val canonicalUrl = resolveRedirects(trimmed)
        DiagnosticLogger.log("FacebookResolver", "URL canonica: $canonicalUrl")

        var resolvedMediaUrl: String? = null
        var isVideo = canonicalUrl.contains("/reel/", ignoreCase = true) ||
            canonicalUrl.contains("/watch", ignoreCase = true) ||
            canonicalUrl.contains("/videos/", ignoreCase = true) ||
            trimmed.contains("fb.watch", ignoreCase = true)
        var isPhotoCollection = false
        var title: String? = null

        // Tier 1: Cobalt v10
        try {
            DiagnosticLogger.log("FacebookResolver", "Consultando Cobalt v10...")
            val cobaltResult = CobaltInstanceProvider.resolveMedia(canonicalUrl)
            if (cobaltResult != null) {
                resolvedMediaUrl = cobaltResult.url
                isVideo = cobaltResult.isVideo
                isPhotoCollection = !cobaltResult.isVideo
                DiagnosticLogger.log("FacebookResolver", "Cobalt v10 resolvio medio: $resolvedMediaUrl")
            }
        } catch (e: Exception) {
            DiagnosticLogger.log("FacebookResolver", "Cobalt v10 fallo: ${e.message}")
        }

        // Tier 2: SnapSave
        if (resolvedMediaUrl.isNullOrBlank()) {
            try {
                DiagnosticLogger.log("FacebookResolver", "Consultando SnapSave...")
                val snapCandidate = resolveViaSnapSave(canonicalUrl)
                if (snapCandidate != null) {
                    resolvedMediaUrl = snapCandidate.first
                    isVideo = snapCandidate.second
                    isPhotoCollection = !isVideo
                    DiagnosticLogger.log("FacebookResolver", "SnapSave resolvio medio: $resolvedMediaUrl")
                }
            } catch (e: Exception) {
                DiagnosticLogger.log("FacebookResolver", "SnapSave fallo: ${e.message}")
            }
        }

        // Tier 3: OpenGraph / HTML scraping fallback
        if (resolvedMediaUrl.isNullOrBlank()) {
            try {
                DiagnosticLogger.log("FacebookResolver", "Consultando OpenGraph de Facebook...")
                val html = fetchHttpString(canonicalUrl, FB_CRAWLER_USER_AGENT)
                    ?: fetchHttpString(canonicalUrl, USER_AGENT)
                if (!html.isNullOrBlank()) {
                    val ogTitleMatch = Pattern.compile(
                        "property=[\"']og:title[\"']\\s+content=[\"']([^\"']+)[\"']",
                        Pattern.CASE_INSENSITIVE
                    ).matcher(html)
                    if (ogTitleMatch.find()) {
                        title = decodeHtmlEntities(ogTitleMatch.group(1) ?: "")
                    }

                    val videoPatterns = listOf(
                        "property=[\"']og:video:secure_url[\"']\\s+content=[\"']([^\"']+)[\"']",
                        "property=[\"']og:video[\"']\\s+content=[\"']([^\"']+)[\"']",
                        "\"hd_src\"\\s*:\\s*\"([^\"]+)\"",
                        "\"sd_src\"\\s*:\\s*\"([^\"]+)\""
                    )
                    for (pat in videoPatterns) {
                        val m = Pattern.compile(pat, Pattern.CASE_INSENSITIVE).matcher(html)
                        if (m.find()) {
                            val candidate = decodeHtmlEntities(m.group(1) ?: "").replace("\\/", "/")
                            if (candidate.startsWith("http")) {
                                resolvedMediaUrl = candidate
                                isVideo = true
                                break
                            }
                        }
                    }

                    if (resolvedMediaUrl.isNullOrBlank()) {
                        val ogImageMatch = Pattern.compile(
                            "property=[\"']og:image[\"']\\s+content=[\"']([^\"']+)[\"']",
                            Pattern.CASE_INSENSITIVE
                        ).matcher(html)
                        if (ogImageMatch.find()) {
                            val candidate = decodeHtmlEntities(ogImageMatch.group(1) ?: "")
                            if (candidate.startsWith("http") && !candidate.contains("safe_image")) {
                                resolvedMediaUrl = candidate
                                isVideo = false
                                isPhotoCollection = true
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                DiagnosticLogger.log("FacebookResolver", "OpenGraph fallback fallo: ${e.message}")
            }
        }

        val finalUrl = resolvedMediaUrl
            ?: throw IllegalStateException("No se pudo extraer el video o imagen de Facebook. Verifica que la publicacion sea publica.")

        val ext = if (isVideo) "mp4" else "jpg"
        val outFile = File(context.cacheDir, "fb_media_${UUID.randomUUID()}.$ext")
        downloadFile(finalUrl, outFile)

        if (isVideo) {
            try {
                TikTokMediaResolver.normalizeMp4Brands(outFile)
            } catch (e: Exception) {
                DiagnosticLogger.log("FacebookResolver", "Aviso normalizando MP4: ${e.message}")
            }
        }

        return FacebookMediaResult(
            file = outFile,
            username = null,
            title = title?.take(80),
            isVideo = isVideo,
            isPhotoCollection = isPhotoCollection
        )
    }

    private fun resolveRedirects(urlStr: String): String {
        var current = urlStr
        repeat(4) {
            try {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "HEAD"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                val code = conn.responseCode
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (code in 300..399 && !location.isNullOrBlank()) {
                    current = if (location.startsWith("http")) location else URL(URL(current), location).toString()
                } else {
                    return current
                }
            } catch (_: Exception) {
                return current
            }
        }
        return current
    }

    private fun resolveViaSnapSave(targetUrl: String): Pair<String, Boolean>? {
        val url = URL("https://snapsave.app/action.php?lang=en")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Origin", "https://snapsave.app")
            setRequestProperty("Referer", "https://snapsave.app/")
        }
        val body = "url=${URLEncoder.encode(targetUrl, "UTF-8")}"
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

        if (conn.responseCode !in 200..299) return null
        val response = conn.inputStream.bufferedReader().use { it.readText() }

        val hrefMatcher = Pattern.compile("https?://[^\"'\\\\\\s]+(?:fbcdn\\.net|snapcdn\\.app)[^\"'\\\\\\s]*")
            .matcher(response)
        while (hrefMatcher.find()) {
            val candidate = hrefMatcher.group(0)?.replace("\\/", "/") ?: continue
            val isVid = !candidate.contains(".jpg", ignoreCase = true) && !candidate.contains(".png", ignoreCase = true)
            return candidate to isVid
        }
        return null
    }

    private fun fetchHttpString(urlStr: String, userAgent: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", userAgent)
        }
        return if (conn.responseCode in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            null
        }
    }

    private fun downloadFile(urlStr: String, destFile: File) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
        }
        if (conn.responseCode !in 200..299) {
            throw IllegalStateException("Error HTTP ${conn.responseCode} al descargar medio de Facebook")
        }
        val input: InputStream = conn.inputStream
        FileOutputStream(destFile).use { output ->
            val buffer = ByteArray(8192)
            var total = 0L
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                total += read
                if (total > MAX_DOWNLOAD_SIZE_BYTES) {
                    throw IllegalStateException("El archivo de Facebook excede el limite de 50 MB.")
                }
                output.write(buffer, 0, read)
            }
        }
    }

    private fun decodeHtmlEntities(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
