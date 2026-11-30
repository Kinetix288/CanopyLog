package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "grow_tents")
data class GrowTentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dimensionsLabel: String = "120×120×200 cm",
    val lightWattage: Int = 480,
    val defaultSubstrate: SubstrateType = SubstrateType.COCO_COIR,
    val lightSchedule: String = "18/6",
    val createdAt: Long = System.currentTimeMillis(),
    val substrateProfileId: Long? = null
)

@Entity(
    tableName = "plants",
    foreignKeys = [
        ForeignKey(
            entity = GrowTentEntity::class,
            parentColumns = ["id"],
            childColumns = ["tentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("tentId")]
)
data class PlantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tentId: Long?,
    val name: String,
    val strainName: String,
    val breeder: String,
    val genetics: PlantGenetics,
    val photoperiodType: PhotoperiodType,
    val origin: PlantOrigin,
    val substrate: SubstrateType,
    val customSubstrateLabel: String = "",
    val expectedFloweringWeeks: Int? = null,
    val plantedAt: Long,
    val currentPhase: GrowthPhase,
    val phaseChangedAt: Long,
    val notes: String = "",
    val isArchived: Boolean = false,
    val substrateProfileId: Long? = null
)

@Entity(
    tableName = "phase_transitions",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId")]
)
data class PhaseTransitionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val phase: GrowthPhase,
    val transitionedAt: Long,
    val notes: String = ""
)

@Entity(
    tableName = "feeding_logs",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("loggedAt")]
)
data class FeedingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val loggedAt: Long,
    val waterVolumeLiters: Double,
    val nutrientBrand: String = "",
    val additivesSummary: String = "",
    val inputPh: Double? = null,
    val runoffPh: Double? = null,
    val inputEc: Double? = null,
    val runoffEc: Double? = null,
    val inputPpm: Int? = null,
    val runoffPpm: Int? = null,
    val isFlush: Boolean = false,
    val notes: String = "",
    val reservoirId: Long? = null
)

@Entity(
    tableName = "environment_logs",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("loggedAt")]
)
data class EnvironmentLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long? = null,
    val tentId: Long? = null,
    val loggedAt: Long,
    val tempCelsius: Double,
    val humidityPct: Double,
    val vpdKpa: Double,
    val co2Ppm: Int? = null,
    val lightSchedule: String = "18/6",
    val lightDistanceCm: Double? = null,
    val ppfd: Int? = null,
    val dli: Double? = null,
    val notes: String = ""
)

@Entity(
    tableName = "care_health_logs",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("loggedAt")]
)
data class CareHealthLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val loggedAt: Long,
    val isHealthIssue: Boolean,
    val trainingType: TrainingAndCareType? = null,
    val customActionLabel: String = "",
    val healthIssueType: HealthIssueType = HealthIssueType.NONE,
    val severity: String = "Low",
    val treatmentNotes: String = ""
)

@Entity(
    tableName = "plant_photos",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("capturedAt")]
)
data class PlantPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val filePath: String,
    val capturedAt: Long,
    val ageDaysAtCapture: Int,
    val phaseAtCapture: GrowthPhase,
    val caption: String = ""
)

@Entity(
    tableName = "harvest_records",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["plantId"], unique = true)]
)
data class HarvestRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val harvestedAt: Long = System.currentTimeMillis(),
    val clearPct: Int = 15,
    val cloudyPct: Int = 70,
    val amberPct: Int = 15,
    val wetTrimGrams: Double = 0.0,
    val dryYieldGrams: Double = 0.0,
    val lightWattage: Int = 480,
    val curingHumidityPct: Double? = null,
    val notes: String = ""
)

@Entity(
    tableName = "grow_reminders",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId"), Index("dueAt")]
)
data class GrowReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val type: ReminderType,
    val title: String,
    val notes: String = "",
    val dueAt: Long,
    val repeatIntervalDays: Int = 0,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val lastNotifiedAt: Long? = null
)

data class RecipeAdditive(
    val name: String,
    val mlPerLiter: Double
)

@Entity(tableName = "nutrient_recipes")
data class NutrientRecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nutrientBrand: String,
    val additivesJson: String, // JSON array of { "name": String, "mlPerLiter": Double }
    val phAdjustDirection: String = "pH Down", // "pH Down" or "pH Up"
    val phAdjustMlPerLiter: Double = 0.0,
    val targetPh: Double? = null,
    val targetEc: Double? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phase_target_overrides")
data class PhaseTargetOverrideEntity(
    @PrimaryKey val phase: GrowthPhase,
    val phMin: Double,
    val phMax: Double,
    val ecMin: Double,
    val ecMax: Double,
    val vpdMin: Double,
    val vpdMax: Double
)

@Entity(
    tableName = "curing_batches",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("plantId")]
)
data class CuringBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long? = null,
    val label: String,
    val strainName: String = "",
    val startedAt: Long = System.currentTimeMillis(),
    val burpIntervalHours: Int = 24,
    val lastBurpedAt: Long = System.currentTimeMillis(),
    val burpCount: Int = 0,
    val currentHumidityPct: Double? = null,
    val targetMinHumidityPct: Double = 58.0,
    val targetMaxHumidityPct: Double = 62.0,
    val openTimerEndAt: Long? = null,
    val isCompleted: Boolean = false,
    val notes: String = ""
)

@Entity(
    tableName = "grow_expenses",
    foreignKeys = [
        ForeignKey(
            entity = PlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = GrowTentEntity::class,
            parentColumns = ["id"],
            childColumns = ["tentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("plantId"), Index("tentId"), Index("incurredAt")]
)
data class GrowExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long? = null,
    val tentId: Long? = null,
    val category: ExpenseCategory,
    val amount: Double,
    val description: String = "",
    val incurredAt: Long = System.currentTimeMillis(),
    val isCapitalEquipment: Boolean = false,
    val amortizeGrows: Int = 1
)

@Entity(tableName = "feed_recipes")
data class FeedRecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val stageTag: String = "Veg",
    val unitMode: RecipeUnitMode = RecipeUnitMode.ML_PER_L,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "feed_recipe_steps",
    foreignKeys = [
        ForeignKey(
            entity = FeedRecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId")]
)
data class FeedRecipeStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val sortOrder: Int = 0,
    val productName: String,
    val dosePerUnit: Double,
    val mixNote: String = ""
)

@Entity(
    tableName = "reservoirs",
    foreignKeys = [
        ForeignKey(
            entity = GrowTentEntity::class,
            parentColumns = ["id"],
            childColumns = ["tentId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = FeedRecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["activeRecipeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("tentId"), Index("activeRecipeId")]
)
data class ReservoirEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tentId: Long? = null,
    val label: String,
    val capacityLiters: Double = 47.0,
    val waterSource: WaterSource = WaterSource.RO,
    val activeRecipeId: Long? = null,
    val filledAt: Long = System.currentTimeMillis(),
    val initialPh: Double? = null,
    val initialEc: Double? = null,
    val lastCheckedPh: Double? = null,
    val lastCheckedAt: Long? = null,
    val flushIntervalDays: Int = 14,
    val lastFlushedAt: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(
    tableName = "ph_dosing_logs",
    indices = [Index("waterSource"), Index("loggedAt")]
)
data class PhDosingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val waterSource: WaterSource,
    val direction: PhDirection,
    val stockLabel: String = "Working Stock",
    val volumeLiters: Double,
    val startPh: Double,
    val endPh: Double,
    val doseMl: Double,
    val loggedAt: Long = System.currentTimeMillis()
)

data class SubstrateComponent(
    val name: String,
    val percent: Double
)

data class SubstrateAmendment(
    val name: String,
    val amountPerLiter: Double,
    val unitLabel: String = "g/L"
)

@Entity(tableName = "substrate_profiles")
data class SubstrateProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mediumType: SubstrateMediumType,
    val componentsJson: String = "[]",
    val amendmentsJson: String = "[]",
    val targetPhMin: Double = 5.7,
    val targetPhMax: Double = 6.2,
    val ecGuidance: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "substrate_conditioning_batches",
    foreignKeys = [
        ForeignKey(
            entity = SubstrateProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("profileId")]
)
data class SubstrateConditioningBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long? = null,
    val label: String,
    val startedAt: Long = System.currentTimeMillis(),
    val targetReadyAt: Long = System.currentTimeMillis() + 14L * 86_400_000L,
    val amendmentNotes: String = "",
    val isCompleted: Boolean = false,
    val notes: String = ""
)
