package com.example.data.model

enum class PlantGenetics(val label: String) {
    INDICA("Indica"),
    SATIVA("Sativa"),
    HYBRID("Hybrid")
}

enum class PhotoperiodType(val label: String) {
    PHOTOPERIOD("Photoperiod"),
    AUTOFLOWER("Autoflower")
}

enum class PlantOrigin(val label: String) {
    SEED("Seed"),
    CLONE("Clone")
}

enum class SubstrateType(
    val label: String,
    val phMin: Double,
    val phMax: Double,
    val ecMaxMul: Double
) {
    SOIL("Soil", 6.0, 7.0, 1.0),
    COCO_COIR("Coco Coir", 5.5, 6.5, 1.15),
    HYDRO("Hydroponics", 5.5, 6.2, 1.2)
}

enum class GrowthPhase(
    val label: String,
    val shortLabel: String,
    val stepIndex: Int,
    val vpdMin: Double,
    val vpdMax: Double,
    val ecMin: Double,
    val ecMax: Double
) {
    GERMINATION("Germination", "Germ", 0, 0.4, 0.8, 0.0, 0.4),
    SEEDLING("Seedling", "Seed", 1, 0.4, 0.8, 0.4, 0.8),
    VEGETATIVE("Vegetative", "Veg", 2, 0.8, 1.2, 1.0, 1.8),
    PRE_FLOWER("Pre-Flower", "Pre", 3, 1.0, 1.3, 1.4, 2.0),
    FLOWERING("Flowering", "Flower", 4, 1.2, 1.6, 1.6, 2.4),
    FLUSHING("Flushing", "Flush", 5, 1.2, 1.6, 0.0, 0.5),
    DRYING("Drying", "Dry", 6, 0.8, 1.1, 0.0, 0.0),
    CURING("Curing", "Cure", 7, 0.6, 0.9, 0.0, 0.0);

    fun nextPhase(): GrowthPhase? = entries.getOrNull(stepIndex + 1)
}

enum class TrainingAndCareType(val label: String) {
    TOPPING("Topping"),
    FIMMING("FIMming"),
    LST("LST"),
    DEFOLIATION("Defoliation"),
    LOLLIPOPPING("Lollipopping"),
    SUPERCROPPING("Supercropping"),
    TRANSPLANTING("Transplanting"),
    FOLIAR_SPRAY("Foliar Spray")
}

enum class HealthIssueType(val label: String) {
    NONE("Healthy / Note"),
    PEST_SIGHTING("Pest Sighting"),
    NUTRIENT_DEFICIENCY("Nutrient Deficiency"),
    NUTRIENT_TOXICITY("Nutrient Toxicity"),
    ROOT_STRESS("Root Stress"),
    LIGHT_BURN("Light / Heat Stress"),
    MOLD_HUMIDITY("Mold / Humidity")
}

enum class ReminderType(val label: String) {
    WATERING("Watering"),
    FEEDING("Feeding"),
    PHASE_CHECK("Phase Check"),
    TRAINING("Training")
}

enum class UnitSystem(val label: String) {
    METRIC("Metric"),
    IMPERIAL("Imperial")
}

enum class TempUnit(val label: String, val symbol: String) {
    CELSIUS("Celsius (°C)", "°C"),
    FAHRENHEIT("Fahrenheit (°F)", "°F")
}

enum class VolumeUnit(val label: String, val symbol: String) {
    LITERS("Liters (L)", "L"),
    GALLONS("Gallons (gal)", "gal")
}

enum class ConductivityScale(val label: String, val shortLabel: String) {
    EC("EC (mS/cm)", "EC"),
    PPM_500("PPM 500", "PPM"),
    PPM_700("PPM 700", "PPM")
}

enum class WeightUnit(val label: String, val symbol: String) {
    GRAMS("Grams (g)", "g"),
    OUNCES("Ounces (oz)", "oz")
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    OLED_BLACK("OLED Black"),
    LIGHT("Minimal Light")
}

enum class AccentPalette(val label: String) {
    SAGE("Sage"),
    EMERALD("Emerald"),
    SLATE("Slate"),
    AMBER("Amber"),
    MONOCHROME("Monochrome")
}

enum class DashboardMetric(val label: String) {
    AGE("Age"),
    PHASE_PROGRESS("Phase Bar"),
    LAST_WATERED("Watered"),
    INPUT_PH("pH"),
    EC_PPM("EC / PPM"),
    VPD("VPD"),
    DLI("DLI")
}

enum class DashboardSection(val label: String) {
    SUMMARY("Overview Header"),
    WEEKLY_SUMMARY("Weekly Summary"),
    ACTIVE_CANOPY("Active Canopy"),
    UPCOMING_CARE("Upcoming Reminders")
}

enum class ExpenseCategory(val label: String) {
    ELECTRICITY("Electricity"),
    NUTRIENTS("Nutrients"),
    SEEDS_CLONES("Seeds & Clones"),
    SUBSTRATE("Substrate"),
    EQUIPMENT("Equipment"),
    OTHER("Other")
}

enum class RangeStatus(val label: String) {
    OPTIMAL("Optimal"),
    LOW("Low"),
    HIGH("High"),
    UNKNOWN("No Data")
}

enum class WaterSource(val label: String, val shortLabel: String) {
    RO("RO Water", "RO"),
    TAP("Tap Water", "Tap"),
    BLENDED("Blended", "Blend")
}

enum class PhDirection(val label: String) {
    DOWN("pH Down"),
    UP("pH Up")
}

enum class RecipeUnitMode(val label: String, val doseUnit: String) {
    ML_PER_L("mL / L", "mL"),
    G_PER_L("g / L", "g"),
    ML_PER_GAL("mL / gal", "mL")
}

enum class SubstrateMediumType(
    val label: String,
    val defaultPhMin: Double,
    val defaultPhMax: Double,
    val defaultEcGuidance: String
) {
    SOIL("Soil", 6.2, 6.8, "Feed 0.8–1.8 EC; runoff 10–15%"),
    COCO_PERLITE("Coco / Perlite", 5.7, 6.2, "Feed 1.2–2.2 EC; 15–20% runoff daily"),
    LIVING_SOIL("Living Soil", 6.3, 7.0, "Water-only / teas; avoid heavy runoff"),
    HYDRO_INERT("Hydro / Inert", 5.5, 6.1, "Maintain 1.0–2.0 EC; drift check daily")
}
