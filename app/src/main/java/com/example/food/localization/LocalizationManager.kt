package com.example.food.localization

import android.content.Context
import android.util.Log
import com.example.food.data.datastore.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object LocalizationManager {

    private const val TAG = "LocalizationManager"

    private val _language = MutableStateFlow(Language.DEFAULT)
    val language: StateFlow<Language> = _language.asStateFlow()

    private val _translator = MutableStateFlow(Translator.EMPTY)
    val translator: StateFlow<Translator> = _translator.asStateFlow()

    @Volatile
    private var initialized = false
    private val initLock = Any()

    private var loader: TranslationLoader? = null
    private var settingsRepository: SettingsRepository? = null
    private var fallbackTranslations: Map<String, String> = emptyMap()
    private val loggedMissingKeys = ConcurrentHashMap.newKeySet<String>()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(context: Context) {
        if (initialized) return

        synchronized(initLock) {
            if (initialized) return

            val appContext = context.applicationContext
            val repo = SettingsRepository(appContext)
            settingsRepository = repo

            val translationLoader = TranslationLoader.fromContext(appContext) { path, error ->
                Log.e(TAG, "Failed to load translation asset: $path", error)
            }
            loader = translationLoader
            fallbackTranslations = translationLoader.load(Language.DEFAULT)

            val savedCode = try {
                runBlocking(Dispatchers.IO) { repo.getSavedLanguageCode() }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to read saved language, falling back to device locale", t)
                null
            }

            val resolvedLanguage = if (!savedCode.isNullOrBlank()) {
                Language.fromCode(savedCode)
            } else {
                detectDeviceLanguage()
            }

            _language.value = resolvedLanguage
            _translator.value = buildTranslator(resolvedLanguage)
            initialized = true
        }
    }

    fun setLanguage(language: Language) {
        _language.value = language
        _translator.value = buildTranslator(language)

        val repo = settingsRepository ?: return
        ioScope.launch {
            try {
                repo.saveLanguageCode(language.code)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to persist language=${language.code}", t)
            }
        }
    }

    fun t(key: String, vararg args: Pair<String, Any?>): String {
        return _translator.value.translate(key, *args)
    }

    fun tOrRaw(text: String): String {
        return _translator.value.translateOrRaw(text)
    }

    private fun detectDeviceLanguage(): Language {
        val deviceLanguageCode = Locale.getDefault().language.lowercase(Locale.ROOT)
        return if (deviceLanguageCode == Language.AMHARIC.code) {
            Language.AMHARIC
        } else {
            Language.ENGLISH
        }
    }

    private fun buildTranslator(language: Language): Translator {
        val currentLoader = loader ?: return Translator.EMPTY
        val currentTranslations = if (language == Language.DEFAULT) {
            fallbackTranslations
        } else {
            currentLoader.load(language)
        }
        return Translator(
            translations = currentTranslations,
            fallbackTranslations = fallbackTranslations,
            onMissing = { missingKey ->
                if (loggedMissingKeys.add(missingKey)) {
                    Log.w(TAG, "Missing translation key: $missingKey")
                }
            }
        )
    }
}
