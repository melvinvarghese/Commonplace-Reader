package im.commonplace.reader.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal data class EpubTypography(
    val textScale: Double = 1.0,
    val lineHeight: Double = 1.4,
    val pageMargins: Double = 1.0,
)

class ReaderPreferences(private val store: DataStore<Preferences>) {
    private val darkReading = booleanPreferencesKey("dark_reading")
    private val textScale = doublePreferencesKey("epub_text_scale")
    private val lineHeight = doublePreferencesKey("epub_line_height")
    private val pageMargins = doublePreferencesKey("epub_page_margins")

    internal fun observeEpubTypography(): Flow<EpubTypography> = store.data.map {
        val defaults = EpubTypography()
        EpubTypography(it[textScale] ?: defaults.textScale, it[lineHeight] ?: defaults.lineHeight,
            it[pageMargins] ?: defaults.pageMargins)
    }

    internal suspend fun setEpubTypography(typography: EpubTypography) {
        store.edit {
            it[textScale] = typography.textScale
            it[lineHeight] = typography.lineHeight
            it[pageMargins] = typography.pageMargins
        }
    }

    fun observeDarkReading(): Flow<Boolean> = store.data.map { it[darkReading] ?: false }
    suspend fun setDarkReading(enabled: Boolean) { store.edit { it[darkReading] = enabled } }
}
