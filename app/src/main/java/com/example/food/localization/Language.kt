package com.example.food.localization

enum class Language(
    val code: String,
    val englishName: String,
    val nativeName: String
) {
    ENGLISH("en", "English", "English"),
    AMHARIC("am", "Amharic", "አማርኛ");

    companion object {
        val DEFAULT: Language = ENGLISH

        fun fromCode(code: String?): Language {
            if (code.isNullOrBlank()) return DEFAULT
            val normalized = code.trim().lowercase()
            val primarySubtag = normalized.substringBefore('-').substringBefore('_')
            return entries.firstOrNull { it.code == normalized || it.code == primarySubtag } ?: DEFAULT
        }
    }
}
