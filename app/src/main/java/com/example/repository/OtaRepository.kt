package com.example.repository

import com.example.model.AppMeta
import com.example.model.OtaReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * GitHub Releases OTA update checker and APK downloader with progress reporting.
 */
internal class OtaRepository(
    private val httpClient: OkHttpClient
) {
    suspend fun checkGithubLatestRelease(repoInput: String): OtaReleaseInfo = withContext(Dispatchers.IO) {
        val cleanRepo = repoInput.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removeSuffix(".git")
            .trim('/')
        require(cleanRepo.contains("/")) { "Repository must be in owner/repo format" }

        val (latestCode, latestBody) = githubGet("https://api.github.com/repos/$cleanRepo/releases/latest")
        if (latestCode in 200..299 && latestBody.isNotBlank()) {
            val parsed = parseReleaseObject(JSONObject(latestBody))
            if (!parsed.apkDownloadUrl.isNullOrBlank()) return@withContext parsed
        } else if (latestCode == 403 || latestCode == 429) {
            throw IllegalStateException("GitHub API rate limit reached (HTTP $latestCode). Try again shortly.")
        }

        val (allRelCode, allRelBody) = githubGet("https://api.github.com/repos/$cleanRepo/releases?per_page=10")
        if (allRelCode in 200..299 && allRelBody.trim().startsWith("[")) {
            val arr = JSONArray(allRelBody)
            var fallbackRelease: OtaReleaseInfo? = null
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false)) continue
                val parsed = parseReleaseObject(obj)
                if (!parsed.apkDownloadUrl.isNullOrBlank()) return@withContext parsed
                if (fallbackRelease == null) fallbackRelease = parsed
            }
            if (fallbackRelease != null) return@withContext fallbackRelease
        }

        if (latestCode == 404 || allRelCode == 404) {
            throw IllegalStateException(
                "No published GitHub Releases found yet for $cleanRepo. Push to main to build a release or use a Direct .apk URL."
            )
        }
        throw IllegalStateException("GitHub API returned HTTP $latestCode for $cleanRepo")
    }

    suspend fun downloadApkWithProgress(
        apkUrl: String,
        destination: File,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        destination.parentFile?.mkdirs()
        if (destination.exists()) destination.delete()

        val downloadClient = httpClient.newBuilder()
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
        val request = Request.Builder()
            .url(apkUrl.trim())
            .header("User-Agent", "Rasagulla-Android/${AppMeta.APP_VERSION}")
            .build()

        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("APK download failed (HTTP ${response.code})")
            val body = response.body ?: throw IllegalStateException("Empty APK response")
            val totalBytes = body.contentLength()
            var copiedBytes = 0L
            var lastPercent = -1

            body.byteStream().use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        copiedBytes += read
                        if (totalBytes > 0L) {
                            val pct = ((copiedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
            if (totalBytes > 0L && copiedBytes != totalBytes) {
                destination.delete()
                throw IllegalStateException("Incomplete APK download ($copiedBytes / $totalBytes bytes). Please retry.")
            }
            val header = ByteArray(4)
            val headerRead = runCatching {
                destination.inputStream().use { it.read(header) }
            }.getOrDefault(0)
            val isValidZip = headerRead == 4 &&
                header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
            if (destination.length() < 1_000_000L || !isValidZip) {
                destination.delete()
                throw IllegalStateException("Downloaded update is not a valid APK file.")
            }
            onProgress(100)
        }
        destination
    }

    private fun githubGet(url: String): Pair<Int, String> {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Rasagulla-Android/${AppMeta.APP_VERSION}")
            .build()
        return httpClient.newCall(req).execute().use { resp -> resp.code to resp.body?.string().orEmpty() }
    }

    private fun parseReleaseObject(root: JSONObject): OtaReleaseInfo {
        val tagName = root.optString("tag_name", "").trim()
        val remoteVersion = tagName.removePrefix("v").removePrefix("V").ifBlank { "0.0.0" }
        val notes = root.optString("body", "").trim().ifBlank { root.optString("name", "Latest Rasagulla update") }
        val publishedIso = root.optString("published_at", "").ifBlank { root.optString("created_at", "") }.trim()

        var apkUrl: String? = null
        var apkName: String? = null
        val assets = root.optJSONArray("assets")
        if (assets != null) {
            val apkAssets = mutableListOf<Pair<String, String>>()
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("http")) {
                    apkAssets.add(name to url)
                }
            }
            val preferred = apkAssets.firstOrNull { it.first.startsWith("Rasagulla", ignoreCase = true) }
                ?: apkAssets.firstOrNull()
            if (preferred != null) {
                apkName = preferred.first
                apkUrl = preferred.second
            }
        }

        return OtaReleaseInfo(
            version = remoteVersion,
            hasUpdate = compareSemver(remoteVersion, AppMeta.APP_VERSION) > 0,
            releaseNotes = notes,
            apkDownloadUrl = apkUrl,
            apkFileName = apkName,
            publishedAtIso = publishedIso,
            publishedAtFormatted = formatReleasePublishedAt(publishedIso)
        )
    }

    private fun formatReleasePublishedAt(isoRaw: String): String {
        val clean = isoRaw.trim()
        if (clean.isBlank()) return ""
        val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ssXXX")
        for (pattern in patterns) {
            val parsedDate = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(clean)
            }.getOrNull()
            if (parsedDate != null) {
                return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).apply { timeZone = TimeZone.getDefault() }.format(parsedDate)
            }
        }
        return ""
    }

    private fun compareSemver(a: String, b: String): Int {
        val partsA = a.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val partsB = b.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val cmp = partsA.getOrElse(i) { 0 }.compareTo(partsB.getOrElse(i) { 0 })
            if (cmp != 0) return cmp
        }
        return 0
    }
}
