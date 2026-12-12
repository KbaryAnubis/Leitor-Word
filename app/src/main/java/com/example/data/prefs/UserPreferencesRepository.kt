package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DarkMoonPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.leitorWordDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "leitorword_preferences"
)

data class UserPreferences(
    val darkMoonEnabled: Boolean = false,
    val darkMoonPreset: DarkMoonPreset = DarkMoonPreset.AMETHYST_NIGHT,
    val screenDimAmount: Float = 0f, // 0.0f..0.45f
    val warmFilterAmount: Float = 0f, // 0.0f..0.35f
    val readerFontSizeSp: Float = 17f,
    val readerLineHeightMultiplier: Float = 1.6f,
    val readerMonospaceMode: Boolean = false,
    val preserveOriginalAlways: Boolean = true,
    val wifiOnlyModelDownload: Boolean = false,
    val docxLosslessMaxCompression: Boolean = true,
    val webUserAgent: String = "LeitorWord-Android/4.0 (PublicAuthorizedReader)",
    val webTimeoutSeconds: Int = 20,
    val webFollowRedirects: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_MOON_ENABLED = booleanPreferencesKey("dark_moon_enabled")
        val DARK_MOON_PRESET = stringPreferencesKey("dark_moon_preset")
        val SCREEN_DIM_AMOUNT = floatPreferencesKey("screen_dim_amount")
        val WARM_FILTER_AMOUNT = floatPreferencesKey("warm_filter_amount")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_LINE_HEIGHT = floatPreferencesKey("reader_line_height")
        val READER_MONOSPACE = booleanPreferencesKey("reader_monospace")
        val PRESERVE_ORIGINAL = booleanPreferencesKey("preserve_original")
        val WIFI_ONLY_MODELS = booleanPreferencesKey("wifi_only_models")
        val DOCX_MAX_COMPRESSION = booleanPreferencesKey("docx_max_compression")
        val WEB_USER_AGENT = stringPreferencesKey("web_user_agent")
        val WEB_TIMEOUT_SECONDS = intPreferencesKey("web_timeout_seconds")
        val WEB_FOLLOW_REDIRECTS = booleanPreferencesKey("web_follow_redirects")
    }

    val preferencesFlow: Flow<UserPreferences> = context.leitorWordDataStore.data.map { prefs ->
        val presetName = prefs[Keys.DARK_MOON_PRESET] ?: DarkMoonPreset.AMETHYST_NIGHT.name
        val preset = runCatching { DarkMoonPreset.valueOf(presetName) }
            .getOrDefault(DarkMoonPreset.AMETHYST_NIGHT)
        UserPreferences(
            darkMoonEnabled = prefs[Keys.DARK_MOON_ENABLED] ?: false,
            darkMoonPreset = preset,
            screenDimAmount = (prefs[Keys.SCREEN_DIM_AMOUNT] ?: 0f).coerceIn(0f, 0.45f),
            warmFilterAmount = (prefs[Keys.WARM_FILTER_AMOUNT] ?: 0f).coerceIn(0f, 0.35f),
            readerFontSizeSp = (prefs[Keys.READER_FONT_SIZE] ?: 17f).coerceIn(13f, 28f),
            readerLineHeightMultiplier = (prefs[Keys.READER_LINE_HEIGHT] ?: 1.6f).coerceIn(1.2f, 2.2f),
            readerMonospaceMode = prefs[Keys.READER_MONOSPACE] ?: false,
            preserveOriginalAlways = prefs[Keys.PRESERVE_ORIGINAL] ?: true,
            wifiOnlyModelDownload = prefs[Keys.WIFI_ONLY_MODELS] ?: false,
            docxLosslessMaxCompression = prefs[Keys.DOCX_MAX_COMPRESSION] ?: true,
            webUserAgent = prefs[Keys.WEB_USER_AGENT]
                ?: "LeitorWord-Android/4.0 (PublicAuthorizedReader)",
            webTimeoutSeconds = (prefs[Keys.WEB_TIMEOUT_SECONDS] ?: 20).coerceIn(5, 60),
            webFollowRedirects = prefs[Keys.WEB_FOLLOW_REDIRECTS] ?: true
        )
    }

    suspend fun setDarkMoonEnabled(enabled: Boolean) {
        context.leitorWordDataStore.edit { it[Keys.DARK_MOON_ENABLED] = enabled }
    }

    suspend fun setDarkMoonPreset(preset: DarkMoonPreset) {
        context.leitorWordDataStore.edit { it[Keys.DARK_MOON_PRESET] = preset.name }
    }

    suspend fun setScreenDimAmount(amount: Float) {
        context.leitorWordDataStore.edit { it[Keys.SCREEN_DIM_AMOUNT] = amount.coerceIn(0f, 0.45f) }
    }

    suspend fun setWarmFilterAmount(amount: Float) {
        context.leitorWordDataStore.edit { it[Keys.WARM_FILTER_AMOUNT] = amount.coerceIn(0f, 0.35f) }
    }

    suspend fun setReaderFontSize(sizeSp: Float) {
        context.leitorWordDataStore.edit { it[Keys.READER_FONT_SIZE] = sizeSp.coerceIn(13f, 28f) }
    }

    suspend fun setReaderLineHeight(multiplier: Float) {
        context.leitorWordDataStore.edit { it[Keys.READER_LINE_HEIGHT] = multiplier.coerceIn(1.2f, 2.2f) }
    }

    suspend fun setReaderMonospace(enabled: Boolean) {
        context.leitorWordDataStore.edit { it[Keys.READER_MONOSPACE] = enabled }
    }

    suspend fun setWifiOnlyModelDownload(enabled: Boolean) {
        context.leitorWordDataStore.edit { it[Keys.WIFI_ONLY_MODELS] = enabled }
    }

    suspend fun setDocxLosslessMaxCompression(enabled: Boolean) {
        context.leitorWordDataStore.edit { it[Keys.DOCX_MAX_COMPRESSION] = enabled }
    }

    suspend fun setWebUserAgent(ua: String) {
        context.leitorWordDataStore.edit {
            it[Keys.WEB_USER_AGENT] = ua.trim().ifBlank { "LeitorWord-Android/4.0 (PublicAuthorizedReader)" }
        }
    }

    suspend fun setWebTimeoutSeconds(seconds: Int) {
        context.leitorWordDataStore.edit { it[Keys.WEB_TIMEOUT_SECONDS] = seconds.coerceIn(5, 60) }
    }

    suspend fun setWebFollowRedirects(enabled: Boolean) {
        context.leitorWordDataStore.edit { it[Keys.WEB_FOLLOW_REDIRECTS] = enabled }
    }
}

