package com.example.ai

import android.util.Log
import com.example.data.TranslationCacheDao
import com.example.data.TranslationCacheEntity
import com.example.model.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

private const val TAG = "TranslationRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class TranslationRepository(
    private val cacheDao: TranslationCacheDao
) {
    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "index" to Schema.integer(description = "Original 0-based input index"),
                        "translated" to Schema.string(description = "Translated industrial maintenance text in the requested language")
                    )
                ),
                description = "Translated entries aligned by index"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are a precision translator for a factory electrical maintenance tracker. " +
                "Translate each entry naturally into the requested target language (English, Marathi, or Hindi) " +
                "while preserving asset codes (e.g., MTR-101, VFD-204), model numbers, technical units (kW, HP, A, V), " +
                "vendor names, and proper nouns verbatim. If a text is already in the target language, return it unchanged."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun loadCachedMap(): Map<String, String> {
        return cacheDao.getAll().associate { it.cacheKey to it.translatedText }
    }

    suspend fun clearCache() {
        cacheDao.clearAll()
    }

    suspend fun translateBatch(
        texts: List<String>,
        targetLanguage: AppLanguage
    ): Result<Map<String, String>> {
        val unique = texts.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (unique.isEmpty()) return Result.success(emptyMap())

        val resultMap = mutableMapOf<String, String>()
        val existingCache = cacheDao.getByLanguage(targetLanguage.code)
            .associateBy { it.cacheKey }

        val toTranslate = mutableListOf<String>()
        unique.forEach { text ->
            val key = cacheKey(targetLanguage, text)
            val cached = existingCache[key]
            if (cached != null) {
                resultMap[key] = cached.translatedText
            } else {
                toTranslate.add(text)
            }
        }

        if (toTranslate.isEmpty()) {
            return Result.success(resultMap)
        }

        return try {
            val payloadArray = JSONArray()
            toTranslate.forEachIndexed { idx, value ->
                payloadArray.put(
                    JSONObject()
                        .put("index", idx)
                        .put("text", value)
                )
            }
            val prompt = "Target language: ${targetLanguage.aiName} (${targetLanguage.nativeLabel}). " +
                "Translate every item in the following JSON array and preserve the index.\n" +
                payloadArray.toString()

            val chunks = toTranslate.chunked(20)
            var offset = 0
            val newCacheEntities = mutableListOf<TranslationCacheEntity>()
            val now = System.currentTimeMillis()

            for (chunk in chunks) {
                val arr = JSONArray()
                chunk.forEachIndexed { idx, value ->
                    arr.put(JSONObject().put("index", offset + idx).put("text", value))
                }
                val chunkPrompt = "Target language: ${targetLanguage.aiName} (${targetLanguage.nativeLabel}). " +
                    "Translate every item accurately:\n$arr"

                val rawJson = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(chunkPrompt).collect { part ->
                        buffer.append(part.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (rawJson.isBlank()) {
                    throw IllegalStateException("Translation service returned an empty response.")
                }

                val root = JSONObject(rawJson)
                val translations = root.getJSONArray("translations")
                for (i in 0 until translations.length()) {
                    val obj = translations.getJSONObject(i)
                    val idx = obj.getInt("index")
                    val translated = obj.getString("translated").trim()
                    if (idx in toTranslate.indices && translated.isNotEmpty()) {
                        val source = toTranslate[idx]
                        val key = cacheKey(targetLanguage, source)
                        resultMap[key] = translated
                        newCacheEntities.add(
                            TranslationCacheEntity(
                                cacheKey = key,
                                targetLang = targetLanguage.code,
                                sourceText = source,
                                translatedText = translated,
                                updatedAt = now
                            )
                        )
                    }
                }
                offset += chunk.size
            }

            if (newCacheEntities.isNotEmpty()) {
                cacheDao.upsertAll(newCacheEntities)
            }
            Result.success(resultMap)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out after fallback attempt", e)
            Result.failure(Exception("Translation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI translation failed", e)
            Result.failure(e)
        }
    }

    companion object {
        fun cacheKey(lang: AppLanguage, sourceText: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("${lang.code}|${sourceText.trim()}".toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
            return "${lang.code}_$hex"
        }

        fun detectLikelyLanguage(text: String): AppLanguage {
            val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
            if (!hasDevanagari) return AppLanguage.EN
            // Marathi-specific characters: ळ (0933) or typical Marathi words
            val marathiHints = listOf("आहे", "आणि", "येत", "झाले", "नाही", "खूप", "वाढले", "ळ")
            return if (marathiHints.any { text.contains(it) }) AppLanguage.MR else AppLanguage.HI
        }
    }
}
