package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentPalette
import com.example.data.model.ConductivityScale
import com.example.data.model.DashboardMetric
import com.example.data.model.DashboardSection
import com.example.data.model.TempUnit
import com.example.data.model.ThemeMode
import com.example.data.model.VolumeUnit
import com.example.data.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "canopylog_prefs")

data class UserPreferences(
    // Theme & Visual Personalization
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPalette: AccentPalette = AccentPalette.SAGE,
    // Granular Units & Scales
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val volumeUnit: VolumeUnit = VolumeUnit.LITERS,
    val conductivityScale: ConductivityScale = ConductivityScale.EC,
    val weightUnit: WeightUnit = WeightUnit.GRAMS,
    // Dashboard Card Metrics & Section Layout
    val visibleCardMetrics: Set<DashboardMetric> = setOf(
        DashboardMetric.AGE,
        DashboardMetric.LAST_WATERED,
        DashboardMetric.INPUT_PH,
        DashboardMetric.VPD
    ),
    val dashboardSectionOrder: List<DashboardSection> = listOf(
        DashboardSection.SUMMARY,
        DashboardSection.WEEKLY_SUMMARY,
        DashboardSection.ACTIVE_CANOPY,
        DashboardSection.UPCOMING_CARE
    ),
    val hiddenDashboardSections: Set<DashboardSection> = emptySet(),
    // Custom Taxonomy (blank by default so user defines their own)
    val customTrainingTags: List<String> = emptyList(),
    val customNutrientBrands: List<String> = emptyList(),
    val customSubstrates: List<String> = emptyList(),
    // Notifications & Quiet Hours
    val notificationsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietStartMinutes: Int = 22 * 60,
    val quietEndMinutes: Int = 7 * 60,
    val leafTempOffsetCelsius: Double = -2.0,
    val darkCycleSafeMode: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val VOLUME_UNIT = stringPreferencesKey("volume_unit")
        val CONDUCTIVITY_SCALE = stringPreferencesKey("conductivity_scale")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val VISIBLE_CARD_METRICS = stringPreferencesKey("visible_card_metrics")
        val DASHBOARD_SECTION_ORDER = stringPreferencesKey("dashboard_section_order")
        val HIDDEN_DASHBOARD_SECTIONS = stringPreferencesKey("hidden_dashboard_sections")
        val CUSTOM_TRAINING_TAGS = stringPreferencesKey("custom_training_tags")
        val CUSTOM_NUTRIENT_BRANDS = stringPreferencesKey("custom_nutrient_brands")
        val CUSTOM_SUBSTRATES = stringPreferencesKey("custom_substrates")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_MINUTES = intPreferencesKey("quiet_start_minutes")
        val QUIET_END_MINUTES = intPreferencesKey("quiet_end_minutes")
        val LEAF_TEMP_OFFSET = doublePreferencesKey("leaf_temp_offset")
        val DARK_CYCLE_SAFE_MODE = booleanPreferencesKey("dark_cycle_safe_mode")
    }

    private val defaultPrefs = UserPreferences()

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val metricsStr = prefs[Keys.VISIBLE_CARD_METRICS]
        val visibleMetrics = if (metricsStr == null) {
            defaultPrefs.visibleCardMetrics
        } else {
            metricsStr.split(",").mapNotNull { runCatching { DashboardMetric.valueOf(it) }.getOrNull() }.toSet()
        }

        val orderStr = prefs[Keys.DASHBOARD_SECTION_ORDER]
        val sectionOrder = if (orderStr == null) {
            defaultPrefs.dashboardSectionOrder
        } else {
            val parsed = orderStr.split(",").mapNotNull { runCatching { DashboardSection.valueOf(it) }.getOrNull() }
            val missing = DashboardSection.entries.filterNot { it in parsed }
            (parsed + missing).distinct()
        }

        val hiddenStr = prefs[Keys.HIDDEN_DASHBOARD_SECTIONS]
        val hiddenSections = if (hiddenStr.isNullOrBlank()) {
            emptySet()
        } else {
            hiddenStr.split(",").mapNotNull { runCatching { DashboardSection.valueOf(it) }.getOrNull() }.toSet()
        }

        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() } ?: AccentPalette.SAGE,
            tempUnit = prefs[Keys.TEMP_UNIT]?.let { runCatching { TempUnit.valueOf(it) }.getOrNull() } ?: TempUnit.CELSIUS,
            volumeUnit = prefs[Keys.VOLUME_UNIT]?.let { runCatching { VolumeUnit.valueOf(it) }.getOrNull() } ?: VolumeUnit.LITERS,
            conductivityScale = prefs[Keys.CONDUCTIVITY_SCALE]?.let { runCatching { ConductivityScale.valueOf(it) }.getOrNull() } ?: ConductivityScale.EC,
            weightUnit = prefs[Keys.WEIGHT_UNIT]?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() } ?: WeightUnit.GRAMS,
            visibleCardMetrics = visibleMetrics,
            dashboardSectionOrder = sectionOrder,
            hiddenDashboardSections = hiddenSections,
            customTrainingTags = decodeList(prefs[Keys.CUSTOM_TRAINING_TAGS], defaultPrefs.customTrainingTags),
            customNutrientBrands = decodeList(prefs[Keys.CUSTOM_NUTRIENT_BRANDS], defaultPrefs.customNutrientBrands),
            customSubstrates = decodeList(prefs[Keys.CUSTOM_SUBSTRATES], defaultPrefs.customSubstrates),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietStartMinutes = prefs[Keys.QUIET_START_MINUTES] ?: (22 * 60),
            quietEndMinutes = prefs[Keys.QUIET_END_MINUTES] ?: (7 * 60),
            leafTempOffsetCelsius = prefs[Keys.LEAF_TEMP_OFFSET] ?: -2.0,
            darkCycleSafeMode = prefs[Keys.DARK_CYCLE_SAFE_MODE] ?: false
        )
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.dataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setVolumeUnit(unit: VolumeUnit) {
        context.dataStore.edit { it[Keys.VOLUME_UNIT] = unit.name }
    }

    suspend fun setConductivityScale(scale: ConductivityScale) {
        context.dataStore.edit { it[Keys.CONDUCTIVITY_SCALE] = scale.name }
    }

    suspend fun setWeightUnit(unit: WeightUnit) {
        context.dataStore.edit { it[Keys.WEIGHT_UNIT] = unit.name }
    }

    suspend fun toggleCardMetric(metric: DashboardMetric) {
        val current = getPreferencesOnce().visibleCardMetrics.toMutableSet()
        if (metric in current) current.remove(metric) else current.add(metric)
        context.dataStore.edit { it[Keys.VISIBLE_CARD_METRICS] = current.joinToString(",") { m -> m.name } }
    }

    suspend fun moveDashboardSection(section: DashboardSection, moveUp: Boolean) {
        val list = getPreferencesOnce().dashboardSectionOrder.toMutableList()
        val idx = list.indexOf(section)
        if (idx < 0) return
        val target = if (moveUp) idx - 1 else idx + 1
        if (target !in list.indices) return
        list.removeAt(idx)
        list.add(target, section)
        context.dataStore.edit { it[Keys.DASHBOARD_SECTION_ORDER] = list.joinToString(",") { s -> s.name } }
    }

    suspend fun toggleSectionVisibility(section: DashboardSection) {
        val hidden = getPreferencesOnce().hiddenDashboardSections.toMutableSet()
        if (section in hidden) hidden.remove(section) else hidden.add(section)
        context.dataStore.edit { it[Keys.HIDDEN_DASHBOARD_SECTIONS] = hidden.joinToString(",") { s -> s.name } }
    }

    suspend fun addCustomTrainingTag(tag: String) {
        val clean = tag.trim()
        if (clean.isBlank()) return
        val next = (getPreferencesOnce().customTrainingTags + clean).distinct()
        context.dataStore.edit { it[Keys.CUSTOM_TRAINING_TAGS] = encodeList(next) }
    }

    suspend fun removeCustomTrainingTag(tag: String) {
        val next = getPreferencesOnce().customTrainingTags.filterNot { it == tag }
        context.dataStore.edit { it[Keys.CUSTOM_TRAINING_TAGS] = encodeList(next) }
    }

    suspend fun addCustomNutrientBrand(brand: String) {
        val clean = brand.trim()
        if (clean.isBlank()) return
        val next = (getPreferencesOnce().customNutrientBrands + clean).distinct()
        context.dataStore.edit { it[Keys.CUSTOM_NUTRIENT_BRANDS] = encodeList(next) }
    }

    suspend fun removeCustomNutrientBrand(brand: String) {
        val next = getPreferencesOnce().customNutrientBrands.filterNot { it == brand }
        context.dataStore.edit { it[Keys.CUSTOM_NUTRIENT_BRANDS] = encodeList(next) }
    }

    suspend fun addCustomSubstrate(sub: String) {
        val clean = sub.trim()
        if (clean.isBlank()) return
        val next = (getPreferencesOnce().customSubstrates + clean).distinct()
        context.dataStore.edit { it[Keys.CUSTOM_SUBSTRATES] = encodeList(next) }
    }

    suspend fun removeCustomSubstrate(sub: String) {
        val next = getPreferencesOnce().customSubstrates.filterNot { it == sub }
        context.dataStore.edit { it[Keys.CUSTOM_SUBSTRATES] = encodeList(next) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QUIET_HOURS_ENABLED] = enabled }
    }

    suspend fun setQuietHoursWindow(startMinutes: Int, endMinutes: Int) {
        context.dataStore.edit {
            it[Keys.QUIET_START_MINUTES] = startMinutes.coerceIn(0, 1439)
            it[Keys.QUIET_END_MINUTES] = endMinutes.coerceIn(0, 1439)
        }
    }

    suspend fun setLeafTempOffset(offsetCelsius: Double) {
        context.dataStore.edit { it[Keys.LEAF_TEMP_OFFSET] = offsetCelsius.coerceIn(-4.0, 0.0) }
    }

    suspend fun setDarkCycleSafeMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_CYCLE_SAFE_MODE] = enabled }
    }

    suspend fun resetToDefaults() {
        context.dataStore.edit { it.clear() }
    }

    private fun encodeList(items: List<String>): String = items.joinToString("||")
    private fun decodeList(raw: String?, fallback: List<String>): List<String> {
        if (raw == null) return fallback
        if (raw.isBlank()) return emptyList()
        return raw.split("||").map { it.trim() }.filter { it.isNotBlank() }
    }
}
