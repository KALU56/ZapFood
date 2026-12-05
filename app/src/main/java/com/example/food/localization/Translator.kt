package com.example.food.localization

class Translator(
    private val translations: Map<String, String>,
    private val fallbackTranslations: Map<String, String> = emptyMap(),
    private val onMissing: (String) -> Unit = {}
) {
    fun translate(key: String, args: Map<String, Any?> = emptyMap()): String {
        val template = translations[key]?.takeIf { it.isNotBlank() }
            ?: fallbackTranslations[key]?.takeIf { it.isNotBlank() }

        if (template == null) {
            onMissing(key)
            return key
        }

        if (args.isEmpty()) {
            return template
        }

        return PLACEHOLDER_REGEX.replace(template) { matchResult ->
            val name = matchResult.groupValues[1]
            if (args.containsKey(name)) {
                args[name]?.toString().orEmpty()
            } else {
                matchResult.value
            }
        }
    }

    fun translate(key: String, vararg args: Pair<String, Any?>): String {
        return translate(key, args.toMap())
    }

    fun has(key: String): Boolean {
        return !translations[key].isNullOrBlank() || !fallbackTranslations[key].isNullOrBlank()
    }

    fun translateOrRaw(text: String): String {
        return if (has(text)) translate(text) else text
    }

    companion object {
        private val PLACEHOLDER_REGEX = Regex("\\{([a-zA-Z0-9_]+)\\}")
        val EMPTY = Translator(emptyMap())
    }
}
