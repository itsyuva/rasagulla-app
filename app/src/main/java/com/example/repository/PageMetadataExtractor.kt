package com.example.repository

import org.jsoup.Jsoup
import java.net.URI
import java.net.URLDecoder

/**
 * Shared URL, title, thumbnail, Cloudflare detection, and live-platform embed metadata helpers.
 */
object PageMetadataExtractor {

    private val GENERIC_TITLES = setOf(
        "", "loading", "loading...", "untitled", "video", "watch", "embed",
        "player", "stream", "luplaylu", "lulustream", "streamwish", "filemoon",
        "vidhide", "doodstream", "voe", "streamtape", "mixdrop", "ok.ru", "vk",
        "dailymotion", "vimeo", "tamildhool", "tamil dhool", "1tamilcrow",
        "tamilcrow", "5movierulz", "movierulz", "home", "index", "404",
        "just a moment", "just a moment...", "attention required",
        "vijay tv", "zee tamil", "sun tv", "sony vizha", "colors tamil",
        "tamil tv", "tamil tv shows"
    )

    fun isCloudflareChallenge(html: String?): Boolean {
        if (html.isNullOrBlank()) return false
        val lower = html.lowercase()
        return lower.contains("<title>just a moment") ||
            lower.contains("cf-browser-verification") ||
            lower.contains("challenge-platform")
    }

    fun getTamilDhoolFallbackUrl(url: String): String? = when {
        Regex("""^https?://(?:www\.)?tamildhool\.tech""", RegexOption.IGNORE_CASE).containsMatchIn(url) ->
            url.replace(Regex("""^https?://(?:www\.)?tamildhool\.tech""", RegexOption.IGNORE_CASE), "https://tamildhool.online")
        Regex("""^https?://(?:www\.)?tamildhool\.online""", RegexOption.IGNORE_CASE).containsMatchIn(url) ->
            url.replace(Regex("""^https?://(?:www\.)?tamildhool\.online""", RegexOption.IGNORE_CASE), "https://www.tamildhool.tech")
        else -> null
    }

    fun getOriginSafe(targetUrl: String): String = runCatching {
        val uri = URI(targetUrl)
        val scheme = uri.scheme ?: return@runCatching ""
        val host = uri.host ?: return@runCatching ""
        val port = if (uri.port > 0) ":${uri.port}" else ""
        "$scheme://$host$port"
    }.getOrDefault("")

    fun getHostLabel(targetUrl: String): String = runCatching {
        URI(targetUrl).host?.removePrefix("www.") ?: "Web"
    }.getOrDefault("Web")

    fun normalizeUrl(raw: String, baseUrl: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        return when {
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.startsWith("//") -> "https:$clean"
            else -> runCatching { URI(baseUrl).resolve(clean).toString() }.getOrDefault("")
        }
    }

    fun convertLivePlatformToEmbed(url: String): String {
        val ytMatch = Regex("""(?:youtube\.com/(?:watch\?v=|live/)|youtu\.be/)([a-zA-Z0-9_-]{6,})""").find(url)
        if (ytMatch != null) {
            return "https://www.youtube-nocookie.com/embed/${ytMatch.groupValues[1]}?autoplay=1"
        }
        val twitchMatch = Regex("""twitch\.tv/([a-zA-Z0-9_]+)""", RegexOption.IGNORE_CASE).find(url)
        if (twitchMatch != null) {
            return "https://player.twitch.tv/?channel=${twitchMatch.groupValues[1]}&parent=localhost&autoplay=true"
        }
        val kickMatch = Regex("""kick\.com/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE).find(url)
        if (kickMatch != null) {
            return "https://player.kick.com/${kickMatch.groupValues[1]}"
        }
        return url
    }

    private fun looksLikeHashOrId(text: String): Boolean {
        val clean = text.trim()
        if (clean.length <= 2) return true
        if (Regex("""^[a-z0-9_-]{6,40}$""", RegexOption.IGNORE_CASE).matches(clean) && !clean.contains(' ')) {
            val hasDigit = clean.any { it.isDigit() }
            val hasLetter = clean.any { it.isLetter() }
            val looksUuid = Regex("""^[0-9a-f-]{16,}$""", RegexOption.IGNORE_CASE).matches(clean)
            if (looksUuid || (hasDigit && hasLetter && !Regex("""^[A-Z][a-z]+\d+$""").matches(clean))) {
                return true
            }
            if (!clean.contains('-') && !clean.contains('_') && clean.length >= 9 &&
                !Regex("""[aeiou]{1,2}[bcdfghjklmnpqrstvwxyz]{1,2}[aeiou]""", RegexOption.IGNORE_CASE).containsMatchIn(clean)
            ) {
                return true
            }
        }
        return false
    }

    fun stripTitleSuffixes(raw: String): String = raw
        .replace(Regex("""<[^>]+>"""), " ")
        .replace(Regex("""\s+"""), " ")
        .replace(
            Regex(
                """\s*[-|–—:]\s*(?:Watch\s+Online.*|Full\s+(?:Episode|Movie|Video).*|Luplaylu.*|LuluStream.*|StreamWish.*|FileMoon.*|VidHide.*|DoodStream.*|StreamTape.*|MixDrop.*|TamilDhool.*|1TamilCrow.*|5MovieRulz.*|OK\.RU.*|Dailymotion.*|Vimeo.*)$""",
                RegexOption.IGNORE_CASE
            ),
            ""
        )
        .replace(Regex("""^(?:Watch|Stream|Download|Embed|Category|Tag|Archives?|Show)\s*:?\s+""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*\b(?:Archives?|Watch\s+Online|Full\s+Episodes?)\b.*$""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s+"""), " ")
        .trim()

    fun isReadableTitle(candidate: String): Boolean {
        val clean = stripTitleSuffixes(candidate)
        if (clean.length < 3 || clean.length > 140) return false
        val lower = clean.lowercase()
        if (lower in GENERIC_TITLES) return false
        if (Regex("""^loading\.{0,3}$""", RegexOption.IGNORE_CASE).matches(lower)) return false
        if (Regex("""^(?:error|403|404|502|503|access denied|cloudflare)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower)) {
            return false
        }
        if (Regex("""(?:disable\s+console|devtools|adblock|enable\s+javascript|please\s+wait|checking\s+your\s+browser|browser\s+not\s+supported)""", RegexOption.IGNORE_CASE).containsMatchIn(lower)) {
            return false
        }
        return !looksLikeHashOrId(clean)
    }

    fun deriveFallbackTitle(targetUrl: String, fallbackIndex: Int = 1): Pair<String, Boolean> {
        runCatching {
            val path = URI(targetUrl).rawPath.orEmpty()
            val segments = path.split('/')
                .map { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it).trim() }
                .filter {
                    it.isNotBlank() &&
                        !Regex("""^(?:e|v|d|f|embed|watch|video|videos|play|player|live|hls|page|\d+)$""", RegexOption.IGNORE_CASE)
                            .matches(it)
                }
            for (segRaw in segments.asReversed()) {
                val seg = segRaw.replace(Regex("""\.(?:html?|php|m3u8?|mpd|mp4|webm|mkv)$""", RegexOption.IGNORE_CASE), "")
                if (seg.isBlank() || looksLikeHashOrId(seg)) continue
                val pretty = seg.split('-', '_')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { part ->
                        if (Regex("""^s\d+$""", RegexOption.IGNORE_CASE).matches(part)) {
                            "Season ${part.drop(1)}"
                        } else {
                            part.replaceFirstChar { c -> c.uppercase() }
                        }
                    }
                if (isReadableTitle(pretty)) return pretty to false
            }
        }
        return "Custom Video $fallbackIndex" to true
    }

    fun extractPageMetadata(
        html: String,
        targetUrl: String,
        unpackedText: String = "",
        fallbackIndex: Int = 1
    ): UniversalExtractor.PageMetadata {
        val doc = Jsoup.parse(html, targetUrl)
        val combined = "$html\n$unpackedText"

        val ogTitle = doc.selectFirst("meta[property=og:title]")?.attr("content")?.trim().orEmpty()
        val metaTitle = doc.selectFirst("meta[name=title], meta[name=twitter:title]")?.attr("content")?.trim().orEmpty()
        val semanticSelectors = listOf(
            "h1.page-title", "h1.entry-title", "h1.archive-title",
            "h1.td-page-title", "h1.jeg_cat_title", "h1.video-title", "main h1", "article h1"
        )
        val semanticH1 = semanticSelectors.asSequence()
            .mapNotNull { doc.selectFirst(it)?.text()?.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val allH1s = doc.select("h1").map { it.text().trim() }
        val jsonLdName = Regex(""""@type"\s*:\s*"VideoObject"[\s\S]{0,600}?"name"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1).orEmpty()
        val titleTag = doc.title().trim()

        val candidates = buildList {
            add(ogTitle)
            add(metaTitle)
            add(semanticH1)
            addAll(allH1s)
            add(jsonLdName)
            add(titleTag)
        }

        var chosenTitle = ""
        var needsUserTitle = false
        for (cand in candidates) {
            val cleaned = stripTitleSuffixes(cand)
            if (isReadableTitle(cleaned)) {
                chosenTitle = cleaned
                break
            }
        }
        if (chosenTitle.isBlank()) {
            val (fallback, needsInput) = deriveFallbackTitle(targetUrl, fallbackIndex)
            chosenTitle = fallback
            needsUserTitle = needsInput
        }

        val rawThumbs = listOf(
            doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty(),
            doc.selectFirst("meta[name=twitter:image]")?.attr("content").orEmpty(),
            Regex("""["']?image["']?\s*[:=]\s*["'](https?://[^"'\s\\]+\.(?:jpg|jpeg|png|webp)[^"'\s\\]*)["']""", RegexOption.IGNORE_CASE)
                .find(combined)?.groupValues?.get(1).orEmpty(),
            doc.selectFirst("video[poster]")?.absUrl("poster").orEmpty(),
            Regex("""poster\s*[:=]\s*["'](https?://[^"'\s\\]+)["']""", RegexOption.IGNORE_CASE)
                .find(combined)?.groupValues?.get(1).orEmpty()
        )
        val thumbnail = rawThumbs.firstNotNullOfOrNull { raw ->
            normalizeUrl(raw.replace("\\/", "/"), targetUrl).takeIf { isValidPosterUrl(it) }
        }.orEmpty()

        return UniversalExtractor.PageMetadata(chosenTitle, needsUserTitle, thumbnail)
    }

    private fun isValidPosterUrl(url: String): Boolean {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        val lower = url.lowercase()
        return !lower.contains("blank.gif") &&
            !lower.contains("1x1") &&
            !lower.contains("spacer") &&
            !lower.contains("placeholder")
    }
}
