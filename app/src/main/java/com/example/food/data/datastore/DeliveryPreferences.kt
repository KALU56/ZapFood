package com.example.food.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.food.data.model.DeliveryAreaFilterPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.deliveryPreferencesDataStore by preferencesDataStore(name = "delivery_preferences")

data class DeliveryPreferencesState(
    val isAvailable: Boolean = true,
    val areaFilters: Set<String> = setOf(DeliveryAreaFilterPolicy.ALL),
    val isLoaded: Boolean = false
)

class DeliveryPreferences(private val context: Context) {
    private val isAvailableKey = booleanPreferencesKey("deliverer_available")
    private val areaFiltersKey = stringSetPreferencesKey("deliverer_area_filters")

    val state: Flow<DeliveryPreferencesState> =
        context.deliveryPreferencesDataStore.data.map { preferences ->
            DeliveryPreferencesState(
                isAvailable = preferences[isAvailableKey] ?: true,
                areaFilters = preferences[areaFiltersKey]
                    ?: setOf(DeliveryAreaFilterPolicy.ALL),
                isLoaded = true
            )
        }

    suspend fun setAvailable(isAvailable: Boolean) {
        context.deliveryPreferencesDataStore.edit { it[isAvailableKey] = isAvailable }
    }

    suspend fun setAreaFilters(filters: Set<String>) {
        context.deliveryPreferencesDataStore.edit { it[areaFiltersKey] = filters }
    }
}
