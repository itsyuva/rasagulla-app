package com.example.repository

import com.example.model.PlayerEngineRole
import com.example.model.StreamSource
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * OpenSSL AES-256-CBC helpers and native signed-API resolver for `play.playallu.xyz/play/v1/<id>`,
 * producing direct 720p HLS playlists for native ExoPlayer playback without WebView clicks.
 */
object PlayalluResolver {

    private const val IDFILE_KEY = "jcLycoRJT6OWjoWspgLMOZwS3aSS0lEn"
    private const val IDUSER_KEY = "PZZ3J3LDbLT0GY7qSA5wW5vchqgpO36O"
    private const val PAYLOAD_KEY = "vlVbUQhkOhoSfyteyzGeeDzU0BHoeTyZ"
    private const val SIGN_SECRET = "KRWN3AdgmxEMcd2vLN1ju9qKe8Feco5h"
    private const val RESPONSE_KEY = "oJwmvmVBajMaRCTklxbfjavpQO7SZpsL"

    internal fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        val len = clean.length / 2
        val out = ByteArray(len)
        for (i in 0 until len) {
            out[i] = ((Character.digit(clean[i * 2], 16) shl 4) + Character.digit(clean[i * 2 + 1], 16)).toByte()
        }
        return out
    }

    internal fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
    }

    internal fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return bytesToHex(digest)
    }

    private fun evpBytesToKey(password: ByteArray, salt: ByteArray): Pair<ByteArray, ByteArray> {
        val derived = ByteArray(48)
        var prev = ByteArray(0)
        var offset = 0
        val md5 = MessageDigest.getInstance("MD5")
        while (offset < 48) {
            md5.reset()
            if (prev.isNotEmpty()) md5.update(prev)
            md5.update(password)
            md5.update(salt)
            prev = md5.digest()
            val toCopy = minOf(prev.size, 48 - offset)
            System.arraycopy(prev, 0, derived, offset, toCopy)
            offset += toCopy
        }
        return derived.copyOfRange(0, 32) to derived.copyOfRange(32, 48)
    }

    internal fun opensslAesDecryptHex(cipherHex: String, passphrase: String): String? = runCatching {
        val raw = hexToBytes(cipherHex)
        if (raw.size <= 16) return@runCatching null
        val header = String(raw, 0, 8, Charsets.US_ASCII)
        if (header != "Salted__") return@runCatching null
        val salt = raw.copyOfRange(8, 16)
        val ct = raw.copyOfRange(16, raw.size)
        val (key, iv) = evpBytesToKey(passphrase.toByteArray(Charsets.UTF_8), salt)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        String(cipher.doFinal(ct), Charsets.UTF_8)
    }.getOrNull()

    internal fun opensslAesEncryptHex(plaintext: String, passphrase: String): String {
        val salt = ByteArray(8).also { SecureRandom().nextBytes(it) }
        val (key, iv) = evpBytesToKey(passphrase.toByteArray(Charsets.UTF_8), salt)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val header = "Salted__".toByteArray(Charsets.US_ASCII)
        val out = ByteArray(header.size + salt.size + encrypted.size)
        System.arraycopy(header, 0, out, 0, header.size)
        System.arraycopy(salt, 0, out, header.size, salt.size)
        System.arraycopy(encrypted, 0, out, header.size + salt.size, encrypted.size)
        return bytesToHex(out)
    }

    fun extractDirectStream(
        client: OkHttpClient,
        embedUrl: String,
        embedHtml: String,
        referer: String
    ): StreamSource? = runCatching {
        val idFileEnc = Regex("""idfile_enc\s*=\s*["']([0-9a-fA-F]+)["']""").find(embedHtml)?.groupValues?.get(1)
        val idUserEnc = Regex("""idUser_enc\s*=\s*["']([0-9a-fA-F]+)["']""").find(embedHtml)?.groupValues?.get(1)
        val domainApi = Regex("""DOMAIN_API\s*=\s*["'](https?://[^"']+)["']""").find(embedHtml)?.groupValues?.get(1)
            ?.trimEnd('/')
            ?: "https://api-play-151024.playallu.xyz/api/tp1ts"

        val idFile = idFileEnc?.let { opensslAesDecryptHex(it, IDFILE_KEY) }
            ?.takeIf { it.isNotBlank() }
            ?: Regex("""/play/v\d+/([a-fA-F0-9]{12,})""").find(embedUrl)?.groupValues?.get(1)
            ?: return@runCatching null
        val idUser = idUserEnc?.let { opensslAesDecryptHex(it, IDUSER_KEY) }
            ?.takeIf { it.isNotBlank() }
            ?: return@runCatching null

        val embedOrigin = PageMetadataExtractor.getOriginSafe(embedUrl).ifBlank { "https://play.playallu.xyz" }
        val domainPlay = PageMetadataExtractor.getOriginSafe(referer)
            .takeIf { it.isNotBlank() && !it.contains("playallu", ignoreCase = true) }
            ?: "https://arivumani.net"

        fun jsonEscape(v: String): String = v.replace("\\", "\\\\").replace("\"", "\\\"")
        val payloadJson = buildString {
            append("""{"idfile":"""").append(jsonEscape(idFile))
            append("""","iduser":"""").append(jsonEscape(idUser))
            append("""","domain_play":"""").append(jsonEscape(domainPlay))
            append("""","platform":"Win32","hlsSupport":true,"jwplayer":{"Browser":{"chrome":true},"OS":{"android":false}}}""")
        }

        val encHex = opensslAesEncryptHex(payloadJson, PAYLOAD_KEY)
        val signature = md5Hex(encHex + SIGN_SECRET)
        val formBody = FormBody.Builder()
            .add("data", "$encHex|$signature")
            .build()

        val req = Request.Builder()
            .url("$domainApi/playiframe")
            .post(formBody)
            .header("User-Agent", UniversalExtractor.DESKTOP_USER_AGENT)
            .header("Origin", embedOrigin)
            .header("Referer", "$embedOrigin/")
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .build()

        val respBody = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            resp.body?.string().orEmpty()
        }
        if (respBody.isBlank()) return@runCatching null

        val rawData = Regex(""""data"\s*:\s*"([^"]+)"""").find(respBody)?.groupValues?.get(1)
            ?.replace("\\/", "/")?.trim().orEmpty()
        if (rawData.isBlank()) return@runCatching null

        val resolvedUrl = when {
            rawData.startsWith("http://") || rawData.startsWith("https://") -> rawData
            else -> opensslAesDecryptHex(rawData, RESPONSE_KEY)?.trim()
        }?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?: return@runCatching null

        StreamSource(
            label = "Playallu Direct HD",
            url = resolvedUrl,
            quality = "720p HLS",
            isDirectVideo = true,
            requestHeaders = mapOf(
                "Referer" to "$embedOrigin/",
                "Origin" to embedOrigin,
                "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT
            ),
            role = PlayerEngineRole.PRIMARY_JW,
            engineLabel = "Playallu HLS",
            extractionStage = "stage-2-embed-host"
        )
    }.getOrNull()
}
