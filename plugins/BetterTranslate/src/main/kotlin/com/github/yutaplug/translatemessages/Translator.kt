package com.github.yutaplug.translatemessages

import com.aliucord.Http
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** Translates message text while leaving mentions, emojis, timestamps, links and code untouched. */
object Translator {
    class Result(val text: String, val sourceLanguage: String?)

    /** A failure with a short reason worth showing to the user. */
    class TranslationException(message: String) : Exception(message)

    sealed class Service {
        object Google : Service()

        object GoogleEnhanced : Service()

        class GooglePa(val key: String) : Service()

        class DeepL(val key: String) : Service()

        /** Any LibreTranslate-compatible endpoint; the key is optional. */
        class Libre(val url: String, val key: String) : Service()
    }

    // Discord tokens and code that translation services would mangle.
    private val protectedPattern = Regex(
        "```[\\s\\S]*?```|`[^`\\n]+`|<a?:\\w+:\\d+>|<(?:@[!&]?|#)\\d+>|<t:-?\\d+(?::[tTdDfFR])?>|https?://\\S+",
    )

    fun translate(text: String, target: String, service: Service): Result {
        when (service) {
            is Service.DeepL -> if (service.key.isEmpty()) throw TranslationException("add your DeepL API key in settings")
            is Service.Libre -> if (service.url.isEmpty()) throw TranslationException("add an API URL in settings")
            Service.Google -> {}
            Service.GoogleEnhanced -> {}
            is Service.GooglePa -> {}
        }
        var source: String? = null
        val out = StringBuilder()
        var last = 0
        fun translateSegment(segment: String) {
            if (segment.none { Character.isLetter(it) }) {
                out.append(segment)
                return
            }
            // Services trim whitespace, so keep the segment's own leading and trailing whitespace.
            val start = segment.indexOfFirst { !Character.isWhitespace(it) }
            val end = segment.indexOfLast { !Character.isWhitespace(it) } + 1
            val result = request(segment.substring(start, end), target, service)
            if (source == null) source = result.sourceLanguage
            out.append(segment, 0, start).append(result.text).append(segment, end, segment.length)
        }
        for (match in protectedPattern.findAll(text, 0)) {
            translateSegment(text.substring(last, match.range.first))
            out.append(match.value)
            last = match.range.last + 1
        }
        translateSegment(text.substring(last))
        return Result(out.toString(), source)
    }

    private fun request(text: String, target: String, service: Service): Result =
        when (service) {
            Service.Google -> google(text, target)
            Service.GoogleEnhanced -> googleEnhanced(text, target)
            is Service.GooglePa -> googlePa(text, target, service.key)
            is Service.DeepL -> deepL(text, target, service.key)
            is Service.Libre -> libreTranslate(text, target, service.url, service.key)
        }

    private fun googlePa(text: String, target: String, key: String): Result {
        val url = "https://translate-pa.googleapis.com/v1/translateHtml"
        val payload = JSONArray()
            .put(JSONArray().put(text).put("auto").put(target))
            .put("wt_lib")
        var status = 0
        val body = Http.Request(url, "POST")
            .setHeader("X-Goog-Api-Key", key.ifEmpty { DEFAULT_GOOGLE_PA_API_KEY })
            .setHeader("Origin", "https://translate.google.com")
            .setHeader("Content-Type", "application/json+protobuf")
            .executeWithBody(payload.toString())
            .use { response ->
                status = response.statusCode
                if (!response.ok()) return@use null
                response.text()
            }
        if (body == null) {
            throw TranslationException(
                when (status) {
                    429 -> "Google is rate-limiting requests, try again later"
                    in 500..599 -> "Google Translate server error ($status)"
                    else -> "Google Translate error $status"
                },
            )
        }
        val cleaned = try {
            JSONArray(body).getJSONArray(0).getString(0)
        } catch (e: Exception) {
            throw TranslationException("Google returned an unexpected response")
        }
        val out = unescapeHtml(cleaned.replace(PA_PARAGRAPH, "")).trim()
        if (out.isEmpty()) throw TranslationException("Google returned an empty translation")
        return Result(out, null)
    }

    private val PA_PARAGRAPH = Regex("(?i)^\\s*<p\\b[^>]*>|</p\\s*>")

    private fun unescapeHtml(s: String) = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&#x27;", "'")
        .replace("&amp;", "&")

    private const val ENCODED_GOOGLE_PA_API_KEY =
        "0c20081407102c311219535a444c1c2526311c2c3c07333143007b5e285904221021002a657302"

    private val GOOGLE_PA_KEY_MASK = byteArrayOf(
        0x4D, 0x69, 0x72, 0x75, 0x54, 0x69, 0x6D,
        0x65, 0x50, 0x41, 0x32, 0x30, 0x32, 0x36,
    )

    private val DEFAULT_GOOGLE_PA_API_KEY = run {
        val encoded = ByteArray(ENCODED_GOOGLE_PA_API_KEY.length / 2)
        for (i in encoded.indices) {
            encoded[i] = ((Character.digit(ENCODED_GOOGLE_PA_API_KEY[i * 2], 16) shl 4) or
                Character.digit(ENCODED_GOOGLE_PA_API_KEY[i * 2 + 1], 16)).toByte()
        }
        ByteArray(encoded.size) { i ->
            (encoded[i].toInt() xor GOOGLE_PA_KEY_MASK[i % GOOGLE_PA_KEY_MASK.size].toInt()).toByte()
        }.decodeToString()
    }

    private fun deepL(text: String, target: String, key: String): Result {
        // Free-plan keys end in ":fx" and use a separate host. Try the other host if the key is rejected,
        // in case a plan uses a host its key suffix does not suggest.
        val hosts = if (key.endsWith(":fx")) {
            listOf("https://api-free.deepl.com", "https://api.deepl.com")
        } else {
            listOf("https://api.deepl.com", "https://api-free.deepl.com")
        }
        val payload = mapOf("text" to listOf(text), "target_lang" to Languages.deepLTarget(target))
        var status = 0
        for (host in hosts) {
            Http.Request("$host/v2/translate", "POST")
                .setHeader("Authorization", "DeepL-Auth-Key $key")
                .executeWithJson(payload)
                .use { response ->
                    status = response.statusCode
                    if (response.ok()) {
                        val translation = JSONObject(response.text()).getJSONArray("translations").getJSONObject(0)
                        return Result(
                            translation.getString("text"),
                            translation.optString("detected_source_language").takeIf { it.isNotEmpty() },
                        )
                    }
                }
            if (status != 403) break
        }
        throw TranslationException(
            when (status) {
                403 -> "DeepL rejected the API key"
                456 -> "DeepL character limit reached"
                429 -> "too many requests, try again later"
                400 -> "DeepL doesn't support ${Languages.name(target)}"
                else -> "DeepL error $status"
            },
        )
    }

    private fun google(text: String, target: String): Result {
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t" +
            "&tl=" + URLEncoder.encode(target, "UTF-8") + "&q=" + URLEncoder.encode(text, "UTF-8")
        val body = Http.Request(url).execute().use { it.assertOk(); it.text() }
        val json = JSONArray(body)
        val sentences = json.getJSONArray(0)
        val translated = StringBuilder()
        for (i in 0 until sentences.length()) {
            translated.append(sentences.getJSONArray(i).optString(0))
        }
        return Result(translated.toString(), json.optString(2).takeIf { it.isNotEmpty() && it != "null" })
    }

    private fun googleEnhanced(text: String, target: String): Result {
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t" +
            "&tl=" + URLEncoder.encode(target, "UTF-8") + "&q=" + URLEncoder.encode(text, "UTF-8")
        var status = 0
        val body = Http.Request(url).execute().use { response ->
            status = response.statusCode
            if (!response.ok()) return@use null
            response.text()
        }
        if (body == null) {
            throw TranslationException(
                when (status) {
                    429 -> "Google is rate-limiting requests, try again later"
                    in 500..599 -> "Google Translate server error ($status)"
                    else -> "Google Translate error $status"
                },
            )
        }
        val json = JSONArray(body)
        val sentences = json.getJSONArray(0)
        val translated = StringBuilder()
        for (i in 0 until sentences.length()) {
            translated.append(sentences.getJSONArray(i).optString(0))
        }
        if (translated.isEmpty()) throw TranslationException("Google returned an empty translation")
        val source = json.optString(2).takeIf { it.isNotEmpty() && it != "null" }
        return Result(translated.toString(), source)
    }

    private fun libreTranslate(text: String, target: String, apiUrl: String, apiKey: String): Result {
        val payload = mutableMapOf<String, Any>(
            "q" to text,
            "source" to "auto",
            "target" to target,
            "format" to "text",
        )
        if (apiKey.isNotEmpty()) payload["api_key"] = apiKey
        val body = Http.Request(apiUrl, "POST").executeWithJson(payload).use { it.assertOk(); it.text() }
        val json = JSONObject(body)
        return Result(
            json.getString("translatedText"),
            json.optJSONObject("detectedLanguage")?.optString("language")?.takeIf { it.isNotEmpty() },
        )
    }
}
