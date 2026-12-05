package com.example.food.localization

import android.content.Context
import com.google.gson.JsonParser
import java.util.concurrent.ConcurrentHashMap

class TranslationLoader(
    private val readAsset: (String) -> String,
    private val onError: (String, Throwable) -> Unit = { _, _ -> }
) {
    private val cache = ConcurrentHashMap<Language, Map<String, String>>()

    fun load(language: Language): Map<String, String> {
        cache[language]?.let { return it }

        val assetPath = "i18n/${language.code}.json"
        return try {
            val rawJson = readAsset(assetPath)
            val parsed = parseTranslations(rawJson)
            cache[language] = parsed
            parsed
        } catch (t: Throwable) {
            onError(assetPath, t)
            emptyMap()
        }
    }

    private fun parseTranslations(rawJson: String): Map<String, String> {
        val element = JsonParser.parseString(rawJson)
        if (!element.isJsonObject) {
            throw IllegalArgumentException("Translation JSON root must be an object")
        }

        val result = LinkedHashMap<String, String>()
        for ((key, value) in element.asJsonObject.entrySet()) {
            if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                result[key] = value.asString
            }
        }
        return result
    }

    companion object {
        fun fromContext(
            context: Context,
            onError: (String, Throwable) -> Unit = { _, _ -> }
        ): TranslationLoader {
            val appContext = context.applicationContext
            return TranslationLoader(
                readAsset = { path ->
                    appContext.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
                },
                onError = onError
            )
        }
    }
}
