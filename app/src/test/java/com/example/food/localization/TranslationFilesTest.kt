package com.example.food.localization

import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.StringReader

class TranslationFilesTest {

    private val placeholderRegex = Regex("\\{([a-zA-Z0-9_]+)\\}")

    private fun resolveAssetsDir(): File {
        val candidates = listOf(
            File("src/main/assets/i18n"),
            File("app/src/main/assets/i18n")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: error("Could not locate i18n assets directory from ${File(".").absolutePath}")
    }

    private fun parseOrderedWithDuplicateCheck(file: File): LinkedHashMap<String, String> {
        assertTrue("Missing translation file: ${file.absolutePath}", file.exists())
        val content = file.readText(Charsets.UTF_8)
        assertFalse("File ${file.name} contains invalid replacement chars", content.contains('\uFFFD'))

        val result = LinkedHashMap<String, String>()
        JsonReader(StringReader(content)).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                val key = reader.nextName()
                assertFalse("Duplicate key '$key' in ${file.name}", result.containsKey(key))
                assertEquals(
                    "Value for key '$key' in ${file.name} must be a string",
                    JsonToken.STRING,
                    reader.peek()
                )
                val value = reader.nextString()
                assertTrue("Blank value for key '$key' in ${file.name}", value.isNotBlank())
                result[key] = value
            }
            reader.endObject()
        }
        return result
    }

    private fun extractPlaceholders(value: String): Set<String> {
        return placeholderRegex.findAll(value).map { it.groupValues[1] }.toSet()
    }

    @Test
    fun `all language JSON files have identical keys, order, placeholders, and non-blank values`() {
        val i18nDir = resolveAssetsDir()
        val englishMap = parseOrderedWithDuplicateCheck(File(i18nDir, "${Language.ENGLISH.code}.json"))
        assertTrue("en.json must not be empty", englishMap.isNotEmpty())

        for (language in Language.entries) {
            if (language == Language.ENGLISH) continue

            val langFile = File(i18nDir, "${language.code}.json")
            val langMap = parseOrderedWithDuplicateCheck(langFile)

            val missingKeys = englishMap.keys - langMap.keys
            val extraKeys = langMap.keys - englishMap.keys
            assertTrue("${langFile.name} is missing keys: $missingKeys", missingKeys.isEmpty())
            assertTrue("${langFile.name} has extra keys: $extraKeys", extraKeys.isEmpty())

            assertEquals(
                "${langFile.name} must match en.json key order",
                englishMap.keys.toList(),
                langMap.keys.toList()
            )

            for ((key, enValue) in englishMap) {
                val langValue = langMap.getValue(key)
                assertEquals(
                    "Placeholder mismatch for key '$key' in ${langFile.name}",
                    extractPlaceholders(enValue),
                    extractPlaceholders(langValue)
                )
            }
        }
    }
}
