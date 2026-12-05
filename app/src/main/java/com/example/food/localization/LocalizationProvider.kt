package com.example.food.localization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

val LocalTranslator = staticCompositionLocalOf<Translator> { Translator.EMPTY }

@Composable
fun LocalizationProvider(
    content: @Composable () -> Unit
) {
    val translator by LocalizationManager.translator.collectAsState()
    CompositionLocalProvider(LocalTranslator provides translator) {
        content()
    }
}

@Composable
fun t(key: String, vararg args: Pair<String, Any?>): String {
    return LocalTranslator.current.translate(key, *args)
}

@Composable
fun tOrRaw(text: String): String {
    return LocalTranslator.current.translateOrRaw(text)
}

@Composable
fun tEnum(prefix: String, enumValue: Enum<*>): String {
    val translator = LocalTranslator.current
    val key = "$prefix.${enumValue.name.lowercase(Locale.ROOT)}"
    return if (translator.has(key)) translator.translate(key) else enumValue.name
}
