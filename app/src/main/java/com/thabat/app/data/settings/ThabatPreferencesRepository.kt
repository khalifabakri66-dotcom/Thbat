package com.thabat.app.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thabat.app.domain.model.DefaultLocation
import com.thabat.app.domain.model.ThabatSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.thabatDataStore by preferencesDataStore(name = "thabat_settings")

/** Private, durable settings storage. Personal values remain on this device. */
class ThabatPreferencesRepository(private val context: Context) {
    private object Keys {
        val cityId = stringPreferencesKey("selected_city_id")
        val asrRule = stringPreferencesKey("asr_rule")
        val hijriOffset = intPreferencesKey("hijri_offset_days")
    }
    val settings: Flow<ThabatSettings> = context.thabatDataStore.data.map { values ->
        ThabatSettings(
            selectedCityId = values[Keys.cityId] ?: DefaultLocation.alHasahisa.id,
            manualLocationLabel = null,
            prayerCalculationMethodId = "MUSLIM_WORLD_LEAGUE",
            asrCalculationRuleId = values[Keys.asrRule],
            hijriDateOffsetDays = (values[Keys.hijriOffset] ?: 0).coerceIn(-2, 2)
        )
    }
    suspend fun selectCity(cityId: String) {
        require(cityId.isNotBlank())
        context.thabatDataStore.edit { it[Keys.cityId] = cityId }
    }
    suspend fun setAsrRule(ruleId: String) {
        require(ruleId == "SHAFI" || ruleId == "HANAFI")
        context.thabatDataStore.edit { it[Keys.asrRule] = ruleId }
    }
    suspend fun setHijriOffset(days: Int) {
        require(days in -2..2)
        context.thabatDataStore.edit { it[Keys.hijriOffset] = days }
    }
}
