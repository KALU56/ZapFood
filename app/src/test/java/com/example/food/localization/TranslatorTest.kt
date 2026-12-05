package com.example.food.localization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslatorTest {

    @Test
    fun `translate returns value from current language`() {
        val translator = Translator(
            translations = mapOf("common.ok" to "እሺ"),
            fallbackTranslations = mapOf("common.ok" to "OK")
        )

        assertEquals("እሺ", translator.translate("common.ok"))
    }

    @Test
    fun `translate replaces named placeholders`() {
        val translator = Translator(
            translations = mapOf(
                "orders.count" to "{count} ትዕዛዞች አሉዎት",
                "greeting" to "Hello {name}, total is {amount} ETB"
            )
        )

        assertEquals("5 ትዕዛዞች አሉዎት", translator.translate("orders.count", "count" to 5))
        assertEquals(
            "Hello Abebe, total is 250 ETB",
            translator.translate("greeting", "name" to "Abebe", "amount" to 250)
        )
    }

    @Test
    fun `translate falls back to English when missing in current language without reporting missing`() {
        val reported = mutableListOf<String>()
        val translator = Translator(
            translations = mapOf("common.ok" to "እሺ"),
            fallbackTranslations = mapOf(
                "common.ok" to "OK",
                "common.cancel" to "Cancel"
            ),
            onMissing = { reported.add(it) }
        )

        assertEquals("Cancel", translator.translate("common.cancel"))
        assertTrue(reported.isEmpty())
    }

    @Test
    fun `translate returns key and reports missing when absent in both languages`() {
        val reported = mutableListOf<String>()
        val translator = Translator(
            translations = mapOf("common.ok" to "እሺ"),
            fallbackTranslations = mapOf("common.ok" to "OK"),
            onMissing = { reported.add(it) }
        )

        val result = translator.translate("non.existent.key")

        assertEquals("non.existent.key", result)
        assertEquals(listOf("non.existent.key"), reported)
    }

    @Test
    fun `has checks both current and fallback translations`() {
        val translator = Translator(
            translations = mapOf("only.am" to "ሀ"),
            fallbackTranslations = mapOf("only.en" to "EN")
        )

        assertTrue(translator.has("only.am"))
        assertTrue(translator.has("only.en"))
        assertFalse(translator.has("missing.key"))
    }

    @Test
    fun `translateOrRaw translates known keys and passes unknown server messages unchanged`() {
        val reported = mutableListOf<String>()
        val translator = Translator(
            translations = mapOf("error.network" to "የኢንተርኔት ግንኙነት የለም"),
            fallbackTranslations = mapOf("error.network" to "No internet connection"),
            onMissing = { reported.add(it) }
        )

        assertEquals("የኢንተርኔት ግንኙነት የለም", translator.translateOrRaw("error.network"))
        assertEquals(
            "FirebaseAuth: Network error occurred",
            translator.translateOrRaw("FirebaseAuth: Network error occurred")
        )
        assertTrue(reported.isEmpty())
    }

    @Test
    fun `language fromCode resolves supported codes and falls back to default`() {
        assertEquals(Language.ENGLISH, Language.fromCode("en"))
        assertEquals(Language.AMHARIC, Language.fromCode("am"))
        assertEquals(Language.AMHARIC, Language.fromCode(" AM-ET "))
        assertEquals(Language.DEFAULT, Language.fromCode("fr"))
        assertEquals(Language.DEFAULT, Language.fromCode(""))
        assertEquals(Language.DEFAULT, Language.fromCode(null))
    }

    @Test
    fun `translationLoader loads UTF-8 JSON, caches results, and handles errors safely`() {
        var readCalls = 0
        val loader = TranslationLoader(
            readAsset = { path ->
                readCalls++
                assertEquals("i18n/am.json", path)
                """{"common.ok": "እሺ"}"""
            }
        )

        val firstLoad = loader.load(Language.AMHARIC)
        val secondLoad = loader.load(Language.AMHARIC)

        assertEquals(mapOf("common.ok" to "እሺ"), firstLoad)
        assertEquals(firstLoad, secondLoad)
        assertEquals(1, readCalls)

        val errors = mutableListOf<String>()
        val failingLoader = TranslationLoader(
            readAsset = { throw IllegalStateException("Asset missing") },
            onError = { path, _ -> errors.add(path) }
        )
        assertEquals(emptyMap<String, String>(), failingLoader.load(Language.ENGLISH))
        assertEquals(listOf("i18n/en.json"), errors)

        val malformedErrors = mutableListOf<String>()
        val malformedLoader = TranslationLoader(
            readAsset = { "{not valid json" },
            onError = { path, _ -> malformedErrors.add(path) }
        )
        assertEquals(emptyMap<String, String>(), malformedLoader.load(Language.AMHARIC))
        assertEquals(listOf("i18n/am.json"), malformedErrors)
    }
}
