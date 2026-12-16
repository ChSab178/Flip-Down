package com.flipanddown.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.*
import kotlinx.coroutines.flow.*

data class Options(val values: Map<String, String> = emptyMap()) {
    fun int(name: String, fallback: Int = 0) = values[name]?.toIntOrNull() ?: fallback

    fun enabled(name: String, default: Boolean = true) =
        values[name]?.toBooleanStrictOrNull() ?: default

    val customLabels
        get() = values["labels"].orEmpty().lines().filter { it.isNotBlank() }

    val presets
        get() = (values["presets"] ?: "15,25,45,60,90").split(",").mapNotNull(String::toIntOrNull)

    val threshold
        get() = int("minimum", 10)

    val goal
        get() = int("goal", 120)

    val duration
        get() = int("duration", 25)
}

interface SettingsRepository {
    val options: Flow<Options>

    suspend fun save(key: String, value: Any)
}

private val Context.store by preferencesDataStore("settings")

class PreferencesStore @Inject constructor(@ApplicationContext val context: Context) :
    SettingsRepository {
    override val options =
        context.store.data.map { prefs ->
            Options(prefs.asMap().entries.associate { it.key.name to it.value.toString() })
        }

    override suspend fun save(key: String, value: Any) {
        context.store.edit { prefs ->
            prefs[stringPreferencesKey(key)] = value.toString()
            if (key == "accent" && value is Int && value < 0)
                prefs[stringPreferencesKey("customAccent")] = value.toString()
        }
    }
}
