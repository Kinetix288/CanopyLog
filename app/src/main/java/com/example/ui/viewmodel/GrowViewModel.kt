package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.CanopyLogApp
import com.example.ai.AiLookupState
import com.example.ai.CanopyAiService
import com.example.ai.DiagnosticLookupResult
import com.example.ai.LeafDiagnosisResult
import com.example.ai.LiveVoiceState
import com.example.ai.ParsedVoiceLog
import com.example.ai.StrainLookupResult
import com.example.ai.TrichomeAnalysisResult
import com.example.data.local.GrowRepository
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AccentPalette
import com.example.data.model.CareHealthLogEntity
import com.example.data.model.ConductivityScale
import com.example.data.model.CuringBatchEntity
import com.example.data.model.DashboardMetric
import com.example.data.model.DashboardSection
import com.example.data.model.EnvironmentLogEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.FeedRecipeEntity
import com.example.data.model.FeedRecipeStepEntity
import com.example.data.model.FeedingLogEntity
import com.example.data.model.GrowExpenseEntity
import com.example.data.model.GrowReminderEntity
import com.example.data.model.GrowTentEntity
import com.example.data.model.GrowthPhase
import com.example.data.model.HarvestRecordEntity
import com.example.data.model.HealthIssueType
import com.example.data.model.NutrientRecipeEntity
import com.example.data.model.PhDirection
import com.example.data.model.PhDosingLogEntity
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.PhaseTransitionEntity
import com.example.data.model.PhotoperiodType
import com.example.data.model.PlantEntity
import com.example.data.model.PlantGenetics
import com.example.data.model.PlantOrigin
import com.example.data.model.PlantPhotoEntity
import com.example.data.model.RecipeUnitMode
import com.example.data.model.ReminderType
import com.example.data.model.ReservoirEntity
import com.example.data.model.SubstrateConditioningBatchEntity
import com.example.data.model.SubstrateMediumType
import com.example.data.model.SubstrateProfileEntity
import com.example.data.model.SubstrateType
import com.example.data.model.TempUnit
import com.example.data.model.ThemeMode
import com.example.data.model.TrainingAndCareType
import com.example.data.model.VolumeUnit
import com.example.data.model.WaterSource
import com.example.data.model.WeightUnit
import com.example.domain.GrowScienceMath
import com.example.domain.QuietHoursEvaluator
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "GrowViewModel"

data class PlantDashboardItem(
    val plant: PlantEntity,
    val tentName: String,
    val latestFeeding: FeedingLogEntity?,
    val latestEnv: EnvironmentLogEntity?,
    val nextReminder: GrowReminderEntity?
)

data class WeeklyGrowDigest(
    val feedingCount: Int = 0,
    val envCount: Int = 0,
    val avgVpdKpa: Double? = null,
    val careCount: Int = 0,
    val photoCount: Int = 0,
    val completedRemindersCount: Int = 0,
    val curingJarsDue: Int = 0
) {
    val totalActivities: Int
        get() = feedingCount + envCount + careCount + photoCount + completedRemindersCount
}

data class CanopyUiState(
    val tents: List<GrowTentEntity> = emptyList(),
    val plants: List<PlantEntity> = emptyList(),
    val feedingLogs: List<FeedingLogEntity> = emptyList(),
    val environmentLogs: List<EnvironmentLogEntity> = emptyList(),
    val careHealthLogs: List<CareHealthLogEntity> = emptyList(),
    val photos: List<PlantPhotoEntity> = emptyList(),
    val harvestRecords: List<HarvestRecordEntity> = emptyList(),
    val reminders: List<GrowReminderEntity> = emptyList(),
    val recipes: List<NutrientRecipeEntity> = emptyList(),
    val phaseOverrides: Map<GrowthPhase, PhaseTargetOverrideEntity> = emptyMap(),
    val curingBatches: List<CuringBatchEntity> = emptyList(),
    val expenses: List<GrowExpenseEntity> = emptyList(),
    val feedRecipes: List<FeedRecipeEntity> = emptyList(),
    val feedRecipeSteps: List<FeedRecipeStepEntity> = emptyList(),
    val reservoirs: List<ReservoirEntity> = emptyList(),
    val phDosingLogs: List<PhDosingLogEntity> = emptyList(),
    val substrateProfiles: List<SubstrateProfileEntity> = emptyList(),
    val conditioningBatches: List<SubstrateConditioningBatchEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val selectedTentFilterId: Long? = null
) {
    val phDosingAverages: Map<Pair<WaterSource, PhDirection>, Double>
        get() = GrowScienceMath.computePhDosingAverages(phDosingLogs)

    val stepsByRecipeId: Map<Long, List<FeedRecipeStepEntity>>
        get() = feedRecipeSteps.groupBy { it.recipeId }

    val substrateProfileMap: Map<Long, SubstrateProfileEntity>
        get() = substrateProfiles.associateBy { it.id }

    val dashboardItems: List<PlantDashboardItem>
        get() {
            val tentMap = tents.associateBy { it.id }
            return plants
                .filter { !it.isArchived }
                .filter { selectedTentFilterId == null || it.tentId == selectedTentFilterId }
                .map { plant ->
                    PlantDashboardItem(
                        plant = plant,
                        tentName = tentMap[plant.tentId]?.name ?: "Unassigned",
                        latestFeeding = feedingLogs.firstOrNull { it.plantId == plant.id },
                        latestEnv = environmentLogs.firstOrNull {
                            it.plantId == plant.id ||
                                (plant.tentId != null && it.plantId == null && it.tentId == plant.tentId)
                        },
                        nextReminder = reminders
                            .filter { !it.isCompleted && it.plantId == plant.id }
                            .minByOrNull { it.dueAt }
                    )
                }
        }

    val weeklyDigest: WeeklyGrowDigest
        get() {
            val now = System.currentTimeMillis()
            val sevenDaysAgo = now - 7L * 86_400_000L
            val recentFeeds = feedingLogs.count { it.loggedAt >= sevenDaysAgo }
            val recentEnvs = environmentLogs.filter { it.loggedAt >= sevenDaysAgo }
            val avgVpd = if (recentEnvs.isNotEmpty()) recentEnvs.map { it.vpdKpa }.average() else null
            val recentCares = careHealthLogs.count { it.loggedAt >= sevenDaysAgo }
            val recentPhotos = photos.count { it.capturedAt >= sevenDaysAgo }
            val recentDoneRem = reminders.count { it.isCompleted && (it.completedAt ?: 0L) >= sevenDaysAgo }
            val jarsDue = curingBatches.count { batch ->
                !batch.isCompleted && (now - batch.lastBurpedAt) >= batch.burpIntervalHours * 3_600_000L
            }
            return WeeklyGrowDigest(
                feedingCount = recentFeeds,
                envCount = recentEnvs.size,
                avgVpdKpa = avgVpd,
                careCount = recentCares,
                photoCount = recentPhotos,
                completedRemindersCount = recentDoneRem,
                curingJarsDue = jarsDue
            )
        }
}

data class PlantDetailBundle(
    val plant: PlantEntity? = null,
    val tent: GrowTentEntity? = null,
    val transitions: List<PhaseTransitionEntity> = emptyList(),
    val feedingLogs: List<FeedingLogEntity> = emptyList(),
    val environmentLogs: List<EnvironmentLogEntity> = emptyList(),
    val careHealthLogs: List<CareHealthLogEntity> = emptyList(),
    val photos: List<PlantPhotoEntity> = emptyList(),
    val harvestRecord: HarvestRecordEntity? = null,
    val reminders: List<GrowReminderEntity> = emptyList()
)

class GrowViewModel(
    private val appContext: Context,
    private val repository: GrowRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val aiService: CanopyAiService
) : ViewModel() {

    private val selectedTentFilter = MutableStateFlow<Long?>(null)

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages = _toastMessages.asSharedFlow()

    // AI States
    private val _strainLookupState = MutableStateFlow<AiLookupState<StrainLookupResult>>(AiLookupState.Idle)
    val strainLookupState: StateFlow<AiLookupState<StrainLookupResult>> = _strainLookupState.asStateFlow()

    private val _diagnosticLookupState = MutableStateFlow<AiLookupState<DiagnosticLookupResult>>(AiLookupState.Idle)
    val diagnosticLookupState: StateFlow<AiLookupState<DiagnosticLookupResult>> = _diagnosticLookupState.asStateFlow()

    private val _leafDoctorState = MutableStateFlow<AiLookupState<LeafDiagnosisResult>>(AiLookupState.Idle)
    val leafDoctorState: StateFlow<AiLookupState<LeafDiagnosisResult>> = _leafDoctorState.asStateFlow()

    private val _trichomeState = MutableStateFlow<AiLookupState<TrichomeAnalysisResult>>(AiLookupState.Idle)
    val trichomeState: StateFlow<AiLookupState<TrichomeAnalysisResult>> = _trichomeState.asStateFlow()

    private val _liveVoiceState = MutableStateFlow<LiveVoiceState>(LiveVoiceState.Idle)
    val liveVoiceState: StateFlow<LiveVoiceState> = _liveVoiceState.asStateFlow()

    private val _parsedVoiceLog = MutableStateFlow<ParsedVoiceLog?>(null)
    val parsedVoiceLog: StateFlow<ParsedVoiceLog?> = _parsedVoiceLog.asStateFlow()

    private val isRecordingClip = AtomicBoolean(false)
    private var voiceRecordingJob: Job? = null

    private val coreDataFlow = combine(
        repository.tents,
        repository.plants,
        repository.allFeedingLogs,
        repository.allEnvironmentLogs,
        repository.allCareHealthLogs
    ) { tents, plants, feedings, envs, cares ->
        CoreBundle(tents, plants, feedings, envs, cares)
    }

    private val metaDataFlow = combine(
        repository.reminders,
        repository.recipes,
        repository.phaseTargetOverrides,
        prefsRepository.preferencesFlow,
        selectedTentFilter
    ) { reminders, recipes, overrides, prefs, tentFilter ->
        MetaBundle(reminders, recipes, overrides.associateBy { it.phase }, prefs, tentFilter)
    }

    private val extraDataFlow = combine(
        repository.allPhotos,
        repository.allHarvestRecords,
        repository.curingBatches,
        repository.expenses
    ) { photos, harvests, curing, expenses ->
        ExtraBundle(photos, harvests, curing, expenses)
    }

    private val suitePartAFlow = combine(
        repository.feedRecipes,
        repository.feedRecipeSteps,
        repository.reservoirs
    ) { feedRecipes, steps, reservoirs ->
        SuitePartA(feedRecipes, steps, reservoirs)
    }

    private val suitePartBFlow = combine(
        repository.phDosingLogs,
        repository.substrateProfiles,
        repository.conditioningBatches
    ) { phLogs, profiles, condBatches ->
        SuitePartB(phLogs, profiles, condBatches)
    }

    val uiState: StateFlow<CanopyUiState> = combine(
        coreDataFlow,
        metaDataFlow,
        extraDataFlow,
        suitePartAFlow,
        suitePartBFlow
    ) { core, meta, extra, suiteA, suiteB ->
        CanopyUiState(
            tents = core.tents,
            plants = core.plants,
            feedingLogs = core.feedings,
            environmentLogs = core.envs,
            careHealthLogs = core.cares,
            photos = extra.photos,
            harvestRecords = extra.harvests,
            reminders = meta.reminders,
            recipes = meta.recipes,
            phaseOverrides = meta.overrides,
            curingBatches = extra.curing,
            expenses = extra.expenses,
            feedRecipes = suiteA.feedRecipes,
            feedRecipeSteps = suiteA.feedRecipeSteps,
            reservoirs = suiteA.reservoirs,
            phDosingLogs = suiteB.phDosingLogs,
            substrateProfiles = suiteB.substrateProfiles,
            conditioningBatches = suiteB.conditioningBatches,
            preferences = meta.prefs,
            selectedTentFilterId = meta.tentFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CanopyUiState()
    )

    private data class CoreBundle(
        val tents: List<GrowTentEntity>,
        val plants: List<PlantEntity>,
        val feedings: List<FeedingLogEntity>,
        val envs: List<EnvironmentLogEntity>,
        val cares: List<CareHealthLogEntity>
    )

    private data class MetaBundle(
        val reminders: List<GrowReminderEntity>,
        val recipes: List<NutrientRecipeEntity>,
        val overrides: Map<GrowthPhase, PhaseTargetOverrideEntity>,
        val prefs: UserPreferences,
        val tentFilter: Long?
    )

    private data class ExtraBundle(
        val photos: List<PlantPhotoEntity>,
        val harvests: List<HarvestRecordEntity>,
        val curing: List<CuringBatchEntity>,
        val expenses: List<GrowExpenseEntity>
    )

    private data class SuitePartA(
        val feedRecipes: List<FeedRecipeEntity>,
        val feedRecipeSteps: List<FeedRecipeStepEntity>,
        val reservoirs: List<ReservoirEntity>
    )

    private data class SuitePartB(
        val phDosingLogs: List<PhDosingLogEntity>,
        val substrateProfiles: List<SubstrateProfileEntity>,
        val conditioningBatches: List<SubstrateConditioningBatchEntity>
    )

    fun observePlantDetail(plantId: Long): StateFlow<PlantDetailBundle> {
        val partA = combine(
            repository.observePlant(plantId),
            repository.tents,
            repository.observeTransitions(plantId),
            repository.observeFeedingLogs(plantId),
            repository.allEnvironmentLogs
        ) { plant, tents, transitions, feedings, allEnvs ->
            DetailPartA(plant, tents, transitions, feedings, allEnvs)
        }
        val partB = combine(
            repository.observeCareHealthLogs(plantId),
            repository.observePhotos(plantId),
            repository.observeHarvestRecord(plantId),
            repository.reminders
        ) { cares, photos, harvest, reminders ->
            DetailPartB(cares, photos, harvest, reminders)
        }
        return combine(partA, partB) { a, b ->
            val plantTentId = a.plant?.tentId
            val relevantEnvs = a.envs.filter { env ->
                env.plantId == plantId || (plantTentId != null && env.plantId == null && env.tentId == plantTentId)
            }
            PlantDetailBundle(
                plant = a.plant,
                tent = a.tents.firstOrNull { it.id == plantTentId },
                transitions = a.transitions,
                feedingLogs = a.feedings,
                environmentLogs = relevantEnvs,
                careHealthLogs = b.cares,
                photos = b.photos,
                harvestRecord = b.harvest,
                reminders = b.reminders.filter { it.plantId == plantId }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PlantDetailBundle()
        )
    }

    private data class DetailPartA(
        val plant: PlantEntity?,
        val tents: List<GrowTentEntity>,
        val transitions: List<PhaseTransitionEntity>,
        val feedings: List<FeedingLogEntity>,
        val envs: List<EnvironmentLogEntity>
    )

    private data class DetailPartB(
        val cares: List<CareHealthLogEntity>,
        val photos: List<PlantPhotoEntity>,
        val harvest: HarvestRecordEntity?,
        val reminders: List<GrowReminderEntity>
    )

    fun selectTentFilter(tentId: Long?) {
        selectedTentFilter.value = tentId
    }

    // Tents
    fun saveTent(
        id: Long = 0L,
        name: String,
        dimensions: String,
        wattage: Int,
        substrate: SubstrateType,
        lightSchedule: String,
        substrateProfileId: Long? = null
    ) {
        viewModelScope.launch {
            repository.saveTent(
                GrowTentEntity(
                    id = id,
                    name = name.trim(),
                    dimensionsLabel = dimensions.trim().ifBlank { "120×120×200 cm" },
                    lightWattage = wattage.coerceAtLeast(1),
                    defaultSubstrate = substrate,
                    lightSchedule = lightSchedule.ifBlank { "18/6" },
                    substrateProfileId = substrateProfileId
                )
            )
            _toastMessages.emit(if (id == 0L) "Grow space created" else "Grow space updated")
        }
    }

    fun deleteTent(tentId: Long) {
        viewModelScope.launch {
            repository.deleteTent(tentId)
            if (selectedTentFilter.value == tentId) selectedTentFilter.value = null
            _toastMessages.emit("Grow space removed")
        }
    }

    // Plants
    fun createPlant(
        tentId: Long?,
        name: String,
        strainName: String,
        breeder: String,
        genetics: PlantGenetics,
        photoperiodType: PhotoperiodType,
        origin: PlantOrigin,
        substrate: SubstrateType,
        customSubstrateLabel: String,
        expectedFloweringWeeks: Int?,
        initialPhase: GrowthPhase,
        daysAgoStarted: Int,
        notes: String,
        substrateProfileId: Long? = null
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val plantedAt = now - daysAgoStarted.coerceAtLeast(0) * 86_400_000L
            repository.createPlant(
                PlantEntity(
                    tentId = tentId,
                    name = name.trim(),
                    strainName = strainName.trim(),
                    breeder = breeder.trim(),
                    genetics = genetics,
                    photoperiodType = photoperiodType,
                    origin = origin,
                    substrate = substrate,
                    customSubstrateLabel = customSubstrateLabel.trim(),
                    expectedFloweringWeeks = expectedFloweringWeeks,
                    plantedAt = plantedAt,
                    currentPhase = initialPhase,
                    phaseChangedAt = plantedAt,
                    notes = notes.trim(),
                    substrateProfileId = substrateProfileId
                )
            )
            _toastMessages.emit("Added ${strainName.trim()}")
        }
    }

    fun linkPlantSubstrateProfile(plant: PlantEntity, profileId: Long?) {
        viewModelScope.launch {
            repository.updatePlant(plant.copy(substrateProfileId = profileId))
            _toastMessages.tryEmit(if (profileId == null) "Unlinked substrate profile" else "Linked substrate profile")
        }
    }

    fun togglePlantArchive(plant: PlantEntity) {
        viewModelScope.launch {
            repository.updatePlant(plant.copy(isArchived = !plant.isArchived))
            _toastMessages.emit(
                if (plant.isArchived) "Restored ${plant.strainName} to Active"
                else "Archived ${plant.strainName} — view in Plants → Archived"
            )
        }
    }

    fun deletePlant(plantId: Long) {
        viewModelScope.launch {
            repository.deletePlant(plantId)
            _toastMessages.emit("Plant removed")
        }
    }

    fun transitionPhase(plant: PlantEntity, targetPhase: GrowthPhase, notes: String) {
        viewModelScope.launch {
            repository.transitionPlantPhase(plant, targetPhase, notes)
            _toastMessages.emit("${plant.name} moved to ${targetPhase.label}")
        }
    }

    // Feeding & Batch Tent Feeding
    fun logFeeding(
        plantId: Long?,
        batchTentId: Long? = null,
        waterVolumeLiters: Double,
        nutrientBrand: String,
        additivesSummary: String,
        inputPh: Double?,
        runoffPh: Double?,
        inputEc: Double?,
        runoffEc: Double?,
        inputPpm: Int?,
        runoffPpm: Int?,
        isFlush: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            val template = FeedingLogEntity(
                plantId = plantId ?: 0L,
                loggedAt = System.currentTimeMillis(),
                waterVolumeLiters = waterVolumeLiters,
                nutrientBrand = nutrientBrand.trim(),
                additivesSummary = additivesSummary.trim(),
                inputPh = inputPh,
                runoffPh = runoffPh,
                inputEc = inputEc,
                runoffEc = runoffEc,
                inputPpm = inputPpm,
                runoffPpm = runoffPpm,
                isFlush = isFlush,
                notes = notes.trim()
            )
            if (batchTentId != null) {
                val count = repository.logFeedingBatchToTent(batchTentId, template)
                _toastMessages.emit(
                    if (count > 0) "Batch logged to $count plants"
                    else "No active plants in selected grow space"
                )
            } else if (plantId != null && plantId > 0L) {
                repository.logFeeding(template)
                _toastMessages.emit(if (isFlush) "Watering logged" else "Feeding logged")
            }
        }
    }

    fun deleteFeedingLog(id: Long) {
        viewModelScope.launch { repository.deleteFeedingLog(id) }
    }

    // Environment & Batch Tent Environment
    fun logEnvironment(
        plantId: Long?,
        tentId: Long?,
        batchTentId: Long? = null,
        tempCelsius: Double,
        humidityPct: Double,
        co2Ppm: Int?,
        lightSchedule: String,
        lightDistanceCm: Double?,
        ppfd: Int?,
        notes: String
    ) {
        viewModelScope.launch {
            val offset = uiState.value.preferences.leafTempOffsetCelsius
            val vpd = GrowScienceMath.calculateVpdKpa(tempCelsius, humidityPct, offset)
            val dli = ppfd?.let { GrowScienceMath.calculateDli(it, GrowScienceMath.parseLightHours(lightSchedule)) }
            val template = EnvironmentLogEntity(
                plantId = plantId?.takeIf { it > 0L },
                tentId = batchTentId ?: tentId,
                loggedAt = System.currentTimeMillis(),
                tempCelsius = tempCelsius,
                humidityPct = humidityPct,
                vpdKpa = vpd,
                co2Ppm = co2Ppm,
                lightSchedule = lightSchedule.trim().ifBlank { "18/6" },
                lightDistanceCm = lightDistanceCm,
                ppfd = ppfd,
                dli = dli,
                notes = notes.trim()
            )
            if (batchTentId != null) {
                val count = repository.logEnvironmentBatchToTent(batchTentId, template)
                _toastMessages.emit(
                    if (count > 0) "Environment logged to $count plants"
                    else "Environment logged to grow space"
                )
            } else {
                repository.logEnvironment(template)
                _toastMessages.emit("Environment & VPD logged")
            }
        }
    }

    fun deleteEnvironmentLog(id: Long) {
        viewModelScope.launch { repository.deleteEnvironmentLog(id) }
    }

    // Care, Training & Health
    fun logCareOrHealth(
        plantId: Long?,
        batchTentId: Long? = null,
        isHealthIssue: Boolean,
        trainingType: TrainingAndCareType?,
        customActionLabel: String = "",
        healthIssueType: HealthIssueType,
        severity: String,
        treatmentNotes: String
    ) {
        viewModelScope.launch {
            val template = CareHealthLogEntity(
                plantId = plantId ?: 0L,
                loggedAt = System.currentTimeMillis(),
                isHealthIssue = isHealthIssue,
                trainingType = trainingType,
                customActionLabel = customActionLabel.trim(),
                healthIssueType = healthIssueType,
                severity = severity,
                treatmentNotes = treatmentNotes.trim()
            )
            if (batchTentId != null) {
                val count = repository.logCareBatchToTent(batchTentId, template)
                _toastMessages.emit(if (count > 0) "Care action logged to $count plants" else "No active plants in space")
            } else if (plantId != null && plantId > 0L) {
                repository.logCareOrHealth(template)
                _toastMessages.emit(if (isHealthIssue) "Diagnostic saved" else "Care note logged")
            }
        }
    }

    fun deleteCareHealthLog(id: Long) {
        viewModelScope.launch { repository.deleteCareHealthLog(id) }
    }

    // Photos & Harvest
    fun attachPhoto(plant: PlantEntity, uri: Uri, caption: String) {
        viewModelScope.launch {
            val saved = repository.addPlantPhotoFromUri(plant, uri, caption.trim())
            _toastMessages.emit(
                if (saved != null) "Photo tagged Day ${saved.ageDaysAtCapture} (${saved.phaseAtCapture.shortLabel})"
                else "Could not save photo"
            )
        }
    }

    fun deletePhoto(photo: PlantPhotoEntity) {
        viewModelScope.launch {
            repository.deletePhoto(photo)
            _toastMessages.emit("Photo removed")
        }
    }

    fun saveHarvestRecord(record: HarvestRecordEntity) {
        viewModelScope.launch {
            repository.saveHarvestRecord(record)
            _toastMessages.emit("Harvest analytics saved")
        }
    }

    // Nutrient Recipes
    fun saveRecipe(recipe: NutrientRecipeEntity) {
        viewModelScope.launch {
            repository.saveRecipe(recipe)
            _toastMessages.emit("Recipe \"${recipe.name}\" saved")
        }
    }

    fun deleteRecipe(id: Long) {
        viewModelScope.launch {
            repository.deleteRecipe(id)
            _toastMessages.emit("Recipe deleted")
        }
    }

    // Phase Target Overrides
    fun savePhaseTargetOverride(override: PhaseTargetOverrideEntity) {
        viewModelScope.launch {
            repository.savePhaseTargetOverride(override)
            _toastMessages.emit("${override.phase.label} targets updated")
        }
    }

    fun resetPhaseTargetOverride(phase: GrowthPhase) {
        viewModelScope.launch {
            repository.resetPhaseTargetOverride(phase)
            _toastMessages.emit("${phase.label} reset to defaults")
        }
    }

    // Reminders
    fun addReminder(
        plantId: Long,
        type: ReminderType,
        title: String,
        notes: String,
        dueInHours: Int,
        repeatIntervalDays: Int
    ) {
        viewModelScope.launch {
            val dueAt = System.currentTimeMillis() + dueInHours.coerceAtLeast(1) * 3_600_000L
            repository.saveReminder(
                GrowReminderEntity(
                    plantId = plantId,
                    type = type,
                    title = title.trim(),
                    notes = notes.trim(),
                    dueAt = dueAt,
                    repeatIntervalDays = repeatIntervalDays.coerceAtLeast(0)
                )
            )
            ReminderScheduler.triggerImmediateCheck(appContext)
            _toastMessages.emit("Reminder scheduled")
        }
    }

    fun toggleReminderCompleted(reminder: GrowReminderEntity) {
        viewModelScope.launch {
            if (reminder.isCompleted) {
                repository.reopenReminder(reminder)
                _toastMessages.emit("Reminder reopened")
            } else {
                repository.completeReminder(reminder)
                _toastMessages.emit(
                    if (reminder.repeatIntervalDays > 0) "Completed & rescheduled"
                    else "Reminder completed"
                )
            }
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminder(id)
            _toastMessages.emit("Reminder deleted")
        }
    }

    // Preferences & Customization
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { prefsRepository.setThemeMode(mode) } }
    fun setAccentPalette(palette: AccentPalette) { viewModelScope.launch { prefsRepository.setAccentPalette(palette) } }
    fun setTempUnit(unit: TempUnit) { viewModelScope.launch { prefsRepository.setTempUnit(unit) } }
    fun setVolumeUnit(unit: VolumeUnit) { viewModelScope.launch { prefsRepository.setVolumeUnit(unit) } }
    fun setConductivityScale(scale: ConductivityScale) { viewModelScope.launch { prefsRepository.setConductivityScale(scale) } }
    fun setWeightUnit(unit: WeightUnit) { viewModelScope.launch { prefsRepository.setWeightUnit(unit) } }
    fun toggleCardMetric(metric: DashboardMetric) { viewModelScope.launch { prefsRepository.toggleCardMetric(metric) } }
    fun moveDashboardSection(section: DashboardSection, moveUp: Boolean) { viewModelScope.launch { prefsRepository.moveDashboardSection(section, moveUp) } }
    fun toggleSectionVisibility(section: DashboardSection) { viewModelScope.launch { prefsRepository.toggleSectionVisibility(section) } }
    fun addCustomTrainingTag(tag: String) { viewModelScope.launch { prefsRepository.addCustomTrainingTag(tag) } }
    fun removeCustomTrainingTag(tag: String) { viewModelScope.launch { prefsRepository.removeCustomTrainingTag(tag) } }
    fun addCustomNutrientBrand(brand: String) { viewModelScope.launch { prefsRepository.addCustomNutrientBrand(brand) } }
    fun removeCustomNutrientBrand(brand: String) { viewModelScope.launch { prefsRepository.removeCustomNutrientBrand(brand) } }
    fun addCustomSubstrate(sub: String) { viewModelScope.launch { prefsRepository.addCustomSubstrate(sub) } }
    fun removeCustomSubstrate(sub: String) { viewModelScope.launch { prefsRepository.removeCustomSubstrate(sub) } }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNotificationsEnabled(enabled)
            if (enabled) ReminderScheduler.triggerImmediateCheck(appContext)
        }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setQuietHoursEnabled(enabled)
            ReminderScheduler.triggerImmediateCheck(appContext)
        }
    }

    fun setQuietHoursWindow(startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            prefsRepository.setQuietHoursWindow(startMinutes, endMinutes)
            ReminderScheduler.triggerImmediateCheck(appContext)
            _toastMessages.emit("Quiet hours updated")
        }
    }

    fun triggerTestReminderCheck() {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            if (!prefs.notificationsEnabled) {
                _toastMessages.emit("Enable notifications first")
                return@launch
            }
            if (prefs.quietHoursEnabled &&
                QuietHoursEvaluator.isCurrentlyQuiet(prefs.quietStartMinutes, prefs.quietEndMinutes)
            ) {
                val endLabel = QuietHoursEvaluator.formatMinutesOfDay(prefs.quietEndMinutes)
                _toastMessages.emit("Silenced: Quiet Hours active until $endLabel")
                ReminderScheduler.triggerImmediateCheck(appContext)
                return@launch
            }
            val posted = ReminderNotificationHelper.postReminderNotification(
                context = appContext,
                notificationId = 999,
                title = "CanopyLog Reminder Active",
                body = "Watering & feeding reminders are armed outside Quiet Hours."
            )
            _toastMessages.emit(
                if (posted) "Test notification dispatched"
                else "Notification permission not granted"
            )
        }
    }

    // AI — Google Search Grounding (Strain & Diagnostics)
    fun lookupStrain(strainName: String) {
        if (strainName.isBlank()) return
        viewModelScope.launch {
            _strainLookupState.value = AiLookupState.Loading
            try {
                val result = aiService.lookupStrainWithSearch(strainName)
                _strainLookupState.value = AiLookupState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Strain lookup timed out", e)
                _strainLookupState.value = AiLookupState.Error("Lookup timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Strain lookup failed", e)
                _strainLookupState.value = AiLookupState.Error(e.localizedMessage ?: "Lookup failed.")
            }
        }
    }

    fun clearStrainLookup() { _strainLookupState.value = AiLookupState.Idle }

    fun lookupDiagnostic(symptoms: String, substrateLabel: String, phaseLabel: String) {
        if (symptoms.isBlank()) return
        viewModelScope.launch {
            _diagnosticLookupState.value = AiLookupState.Loading
            try {
                val result = aiService.lookupDiagnosticWithSearch(symptoms, substrateLabel, phaseLabel)
                _diagnosticLookupState.value = AiLookupState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Diagnostic lookup timed out", e)
                _diagnosticLookupState.value = AiLookupState.Error("Search timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diagnostic lookup failed", e)
                _diagnosticLookupState.value = AiLookupState.Error(e.localizedMessage ?: "Search failed.")
            }
        }
    }

    fun clearDiagnosticLookup() { _diagnosticLookupState.value = AiLookupState.Idle }

    // AI — Multimodal Leaf Photo Doctor with Telemetry Auto-Injection
    fun buildTelemetryContextForPlant(plant: PlantEntity?): String {
        if (plant == null) return ""
        val state = uiState.value
        val tent = state.tents.firstOrNull { it.id == plant.tentId }
        val profileId = plant.substrateProfileId ?: tent?.substrateProfileId
        val profile = profileId?.let { state.substrateProfileMap[it] }

        val parts = mutableListOf<String>()
        if (profile != null) {
            parts += "Substrate Profile '${profile.name}' (${profile.mediumType.label}, target pH ${profile.targetPhMin}–${profile.targetPhMax}, ${profile.ecGuidance})"
        } else {
            parts += "Substrate ${plant.substrate.label} (target pH ${plant.substrate.phMin}–${plant.substrate.phMax})"
        }

        val lastFeeds = state.feedingLogs.filter { it.plantId == plant.id }.take(3)
        if (lastFeeds.isNotEmpty()) {
            val feedSummary = lastFeeds.joinToString("; ") { f ->
                buildList {
                    f.inputPh?.let { add("in pH %.2f".format(java.util.Locale.US, it)) }
                    f.runoffPh?.let { add("out pH %.2f".format(java.util.Locale.US, it)) }
                    f.inputEc?.let { add("in EC %.2f".format(java.util.Locale.US, it)) }
                    f.runoffEc?.let { add("out EC %.2f".format(java.util.Locale.US, it)) }
                }.joinToString("/")
            }
            if (feedSummary.isNotBlank()) parts += "Last ${lastFeeds.size} feeds: [$feedSummary]"
        }

        val sevenDaysAgo = System.currentTimeMillis() - 7L * 86_400_000L
        val recentEnvs = state.environmentLogs.filter { env ->
            env.loggedAt >= sevenDaysAgo &&
                (env.plantId == plant.id || (plant.tentId != null && env.tentId == plant.tentId))
        }
        if (recentEnvs.isNotEmpty()) {
            val avgVpd = recentEnvs.map { it.vpdKpa }.average()
            val avgTemp = recentEnvs.map { it.tempCelsius }.average()
            val avgRh = recentEnvs.map { it.humidityPct }.average()
            parts += String.format(
                java.util.Locale.US,
                "7d avg climate: %.1f°C, %.0f%% RH, %.2f kPa VPD",
                avgTemp, avgRh, avgVpd
            )
        }
        return parts.joinToString(" | ")
    }

    fun analyzeLeafPhoto(uri: Uri, plant: PlantEntity?, symptoms: String) {
        viewModelScope.launch {
            _leafDoctorState.value = AiLookupState.Loading
            try {
                val jpegBytes = decodeAndCompressLeafImage(uri)
                    ?: throw IllegalStateException("Could not read selected image.")
                val substrateLabel = plant?.let { it.customSubstrateLabel.ifBlank { it.substrate.label } }
                val telemetry = buildTelemetryContextForPlant(plant)
                val result = aiService.analyzeLeafPhoto(
                    jpegBytes = jpegBytes,
                    strainName = plant?.strainName,
                    phaseLabel = plant?.currentPhase?.label,
                    substrateLabel = substrateLabel,
                    telemetryContext = telemetry,
                    userSymptoms = symptoms.trim()
                )
                _leafDoctorState.value = AiLookupState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Leaf Doctor timed out", e)
                _leafDoctorState.value = AiLookupState.Error("Analysis timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Leaf Doctor failed", e)
                _leafDoctorState.value = AiLookupState.Error(e.localizedMessage ?: "Leaf analysis failed.")
            }
        }
    }

    fun clearLeafDoctor() { _leafDoctorState.value = AiLookupState.Idle }

    fun analyzeTrichomePhoto(uri: Uri, plant: PlantEntity?, notes: String) {
        viewModelScope.launch {
            _trichomeState.value = AiLookupState.Loading
            try {
                val jpegBytes = decodeAndCompressLeafImage(uri)
                    ?: throw IllegalStateException("Could not read selected image.")
                val stageDays = plant?.let { GrowScienceMath.computeAgeDays(it.phaseChangedAt) }
                val result = aiService.analyzeTrichomePhoto(
                    jpegBytes = jpegBytes,
                    strainName = plant?.strainName,
                    phaseLabel = plant?.currentPhase?.label,
                    floweringDays = stageDays,
                    userNotes = notes.trim()
                )
                _trichomeState.value = AiLookupState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Trichome analysis timed out", e)
                _trichomeState.value = AiLookupState.Error("Analysis timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Trichome analysis failed", e)
                _trichomeState.value = AiLookupState.Error(e.localizedMessage ?: "Trichome analysis failed.")
            }
        }
    }

    fun clearTrichomeAnalysis() { _trichomeState.value = AiLookupState.Idle }

    fun saveTrichomeAnalysisToPlant(plantId: Long, result: TrichomeAnalysisResult) {
        viewModelScope.launch {
            val noteBody = buildString {
                append("Trichomes: Clear ${result.clearRangePct} · Milky ${result.milkyRangePct} · Amber ${result.amberRangePct}")
                append("\nStage: ${result.maturityStage}")
                append("\nWindow: ${result.harvestWindow}")
                if (result.summary.isNotBlank()) append("\n${result.summary}")
            }
            repository.logCareOrHealth(
                CareHealthLogEntity(
                    plantId = plantId,
                    loggedAt = System.currentTimeMillis(),
                    isHealthIssue = false,
                    customActionLabel = "Trichome Check · ${result.maturityStage}",
                    healthIssueType = HealthIssueType.NONE,
                    severity = "Low",
                    treatmentNotes = noteBody
                )
            )
            _toastMessages.tryEmit("Saved trichome check to plant journal")
        }
    }

    fun saveLeafDiagnosisToPlant(plantId: Long, result: LeafDiagnosisResult) {
        viewModelScope.launch {
            val stepsText = result.recommendedSteps.joinToString("\n") { "• $it" }
            val notes = buildString {
                append(result.likelyIssue)
                if (result.summary.isNotBlank()) append("\n").append(result.summary)
                if (result.environmentCheck.isNotBlank()) append("\nCheck: ").append(result.environmentCheck)
                if (stepsText.isNotBlank()) append("\n").append(stepsText)
            }
            repository.logCareOrHealth(
                CareHealthLogEntity(
                    plantId = plantId,
                    loggedAt = System.currentTimeMillis(),
                    isHealthIssue = result.mappedIssueType != HealthIssueType.NONE,
                    customActionLabel = "Leaf Doctor: ${result.likelyIssue}",
                    healthIssueType = result.mappedIssueType,
                    severity = result.severity,
                    treatmentNotes = notes
                )
            )
            _toastMessages.tryEmit("Saved Leaf Doctor report to health log")
        }
    }

    private suspend fun decodeAndCompressLeafImage(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        val rawBitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return@withContext null

        val maxDim = 1024
        val w = rawBitmap.width
        val h = rawBitmap.height
        val scaled = if (w > maxDim || h > maxDim) {
            val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
            val nw = (w * ratio).toInt().coerceAtLeast(1)
            val nh = (h * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rawBitmap, nw, nh, true).also {
                if (it !== rawBitmap) rawBitmap.recycle()
            }
        } else {
            rawBitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        scaled.recycle()
        out.toByteArray()
    }

    // Dark-Cycle Safe Mode & Leaf Temp Offset
    fun setDarkCycleSafeMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setDarkCycleSafeMode(enabled)
            _toastMessages.tryEmit(if (enabled) "Dark-Cycle Safe Mode ON (disable camera flash)" else "Dark-Cycle Safe Mode OFF")
        }
    }

    fun setLeafTempOffset(offsetC: Double) {
        viewModelScope.launch {
            prefsRepository.setLeafTempOffset(offsetC)
        }
    }

    // Drying & Curing Burp Tracker
    fun saveCuringBatch(
        existingId: Long = 0L,
        plantId: Long?,
        label: String,
        strainName: String,
        burpIntervalHours: Int,
        initialHumidityPct: Double?,
        targetMinHumidityPct: Double = 58.0,
        targetMaxHumidityPct: Double = 62.0,
        startedAt: Long = System.currentTimeMillis(),
        notes: String = ""
    ) {
        viewModelScope.launch {
            val batch = CuringBatchEntity(
                id = existingId,
                plantId = plantId,
                label = label.trim().ifBlank { "Jar #1" },
                strainName = strainName.trim(),
                startedAt = startedAt,
                burpIntervalHours = burpIntervalHours.coerceIn(4, 168),
                lastBurpedAt = startedAt,
                burpCount = 0,
                currentHumidityPct = initialHumidityPct,
                targetMinHumidityPct = targetMinHumidityPct,
                targetMaxHumidityPct = targetMaxHumidityPct,
                notes = notes.trim()
            )
            repository.saveCuringBatch(batch)
            ReminderScheduler.ensurePeriodicCheck(appContext)
            _toastMessages.tryEmit("Curing batch '${batch.label}' started")
        }
    }

    fun logCuringBurp(batch: CuringBatchEntity, humidityPct: Double?, start15MinCloseTimer: Boolean = true) {
        viewModelScope.launch {
            val mins = if (start15MinCloseTimer) 15 else null
            repository.logCuringBurp(batch, humidityPct, openTimerMinutes = mins)
            if (start15MinCloseTimer) {
                ReminderScheduler.scheduleJarCloseAlert(appContext, batch.id, batch.label, 15L)
            }
            val rhPart = humidityPct?.let { " · ${it.toInt()}% RH" }.orEmpty()
            val timerPart = if (start15MinCloseTimer) " · 15m close alert set" else ""
            _toastMessages.tryEmit("Burped ${batch.label}$rhPart$timerPart")
        }
    }

    fun markCuringJarClosed(batch: CuringBatchEntity) {
        viewModelScope.launch {
            repository.clearCuringOpenTimer(batch)
            ReminderScheduler.cancelJarCloseAlert(appContext, batch.id)
            _toastMessages.tryEmit("${batch.label} sealed")
        }
    }

    fun toggleCuringCompleted(batch: CuringBatchEntity) {
        viewModelScope.launch {
            repository.toggleCuringCompleted(batch)
            ReminderScheduler.cancelJarCloseAlert(appContext, batch.id)
            _toastMessages.tryEmit(if (batch.isCompleted) "Reopened ${batch.label}" else "Marked ${batch.label} cure complete")
        }
    }

    fun deleteCuringBatch(id: Long) {
        viewModelScope.launch {
            repository.deleteCuringBatch(id)
            ReminderScheduler.cancelJarCloseAlert(appContext, id)
            _toastMessages.tryEmit("Removed curing batch")
        }
    }

    // Feed Recipes & Steps (Reservoir & AutoPot Batch Mixer)
    fun saveFeedRecipe(
        existingId: Long = 0L,
        name: String,
        stageTag: String,
        unitMode: RecipeUnitMode,
        notes: String,
        steps: List<FeedRecipeStepEntity>
    ) {
        viewModelScope.launch {
            repository.saveFeedRecipeWithSteps(
                recipe = FeedRecipeEntity(
                    id = existingId,
                    name = name.trim().ifBlank { "Feed Schedule" },
                    stageTag = stageTag.trim().ifBlank { "Veg" },
                    unitMode = unitMode,
                    notes = notes.trim()
                ),
                steps = steps
            )
            _toastMessages.tryEmit("Saved feed recipe '${name.trim()}'")
        }
    }

    fun deleteFeedRecipe(id: Long) {
        viewModelScope.launch {
            repository.deleteFeedRecipe(id)
            _toastMessages.tryEmit("Deleted feed recipe")
        }
    }

    // Active Reservoirs
    fun saveReservoir(
        existingId: Long = 0L,
        tentId: Long?,
        label: String,
        capacityLiters: Double,
        waterSource: WaterSource,
        activeRecipeId: Long?,
        initialPh: Double?,
        initialEc: Double?,
        flushIntervalDays: Int,
        notes: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.saveReservoir(
                ReservoirEntity(
                    id = existingId,
                    tentId = tentId,
                    label = label.trim().ifBlank { "AutoPot Tank" },
                    capacityLiters = capacityLiters.coerceAtLeast(1.0),
                    waterSource = waterSource,
                    activeRecipeId = activeRecipeId,
                    filledAt = now,
                    initialPh = initialPh,
                    initialEc = initialEc,
                    lastCheckedPh = initialPh,
                    lastCheckedAt = now,
                    flushIntervalDays = flushIntervalDays.coerceIn(1, 60),
                    lastFlushedAt = now,
                    notes = notes.trim()
                )
            )
            ReminderScheduler.ensurePeriodicCheck(appContext)
            _toastMessages.tryEmit("Saved reservoir '${label.trim()}'")
        }
    }

    fun checkReservoirPhDrift(reservoir: ReservoirEntity, currentPh: Double) {
        viewModelScope.launch {
            repository.checkReservoirDrift(reservoir, currentPh)
            _toastMessages.tryEmit("${reservoir.label} pH check-in: ${String.format(java.util.Locale.US, "%.2f", currentPh)}")
        }
    }

    fun markReservoirFlushed(reservoir: ReservoirEntity) {
        viewModelScope.launch {
            repository.markReservoirFlushed(reservoir)
            _toastMessages.tryEmit("${reservoir.label} marked cleaned & flushed")
        }
    }

    fun logReservoirMixToSpace(reservoir: ReservoirEntity) {
        viewModelScope.launch {
            val state = uiState.value
            val recipe = reservoir.activeRecipeId?.let { id -> state.feedRecipes.firstOrNull { it.id == id } }
            val steps = recipe?.let { state.stepsByRecipeId[it.id].orEmpty() }.orEmpty()
            val summary = if (recipe != null && steps.isNotEmpty()) {
                steps.joinToString(", ") { s ->
                    val scaled = GrowScienceMath.scaleFeedStepDose(s.dosePerUnit, recipe.unitMode, reservoir.capacityLiters)
                    String.format(java.util.Locale.US, "%s %.1f %s", s.productName, scaled, recipe.unitMode.doseUnit)
                }
            } else {
                ""
            }
            val count = repository.logReservoirMixToSpace(
                reservoir = reservoir,
                recipeName = recipe?.name ?: reservoir.label,
                additivesSummary = summary
            )
            _toastMessages.tryEmit(
                if (count > 0) "Logged reservoir mix to $count active plant${if (count == 1) "" else "s"}"
                else "Link a Grow Space with active plants to log mix"
            )
        }
    }

    fun deleteReservoir(id: Long) {
        viewModelScope.launch {
            repository.deleteReservoir(id)
            _toastMessages.tryEmit("Reservoir removed")
        }
    }

    // pH Dosing Logs
    fun logPhDose(
        waterSource: WaterSource,
        direction: PhDirection,
        stockLabel: String,
        volumeLiters: Double,
        startPh: Double,
        endPh: Double,
        doseMl: Double
    ) {
        if (volumeLiters <= 0.0 || doseMl <= 0.0) return
        viewModelScope.launch {
            repository.logPhDose(
                PhDosingLogEntity(
                    waterSource = waterSource,
                    direction = direction,
                    stockLabel = stockLabel.trim().ifBlank { "Working Stock" },
                    volumeLiters = volumeLiters,
                    startPh = startPh,
                    endPh = endPh,
                    doseMl = doseMl,
                    loggedAt = System.currentTimeMillis()
                )
            )
            _toastMessages.tryEmit("Logged pH ${direction.label} shift for ${waterSource.shortLabel}")
        }
    }

    fun deletePhDosingLog(id: Long) {
        viewModelScope.launch {
            repository.deletePhDosingLog(id)
        }
    }

    // Substrate Profiles & Conditioning Batches
    fun saveSubstrateProfile(
        existingId: Long = 0L,
        name: String,
        mediumType: SubstrateMediumType,
        componentsJson: String,
        amendmentsJson: String,
        targetPhMin: Double,
        targetPhMax: Double,
        ecGuidance: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.saveSubstrateProfile(
                SubstrateProfileEntity(
                    id = existingId,
                    name = name.trim().ifBlank { mediumType.label },
                    mediumType = mediumType,
                    componentsJson = componentsJson,
                    amendmentsJson = amendmentsJson,
                    targetPhMin = targetPhMin,
                    targetPhMax = targetPhMax.coerceAtLeast(targetPhMin),
                    ecGuidance = ecGuidance.trim().ifBlank { mediumType.defaultEcGuidance },
                    notes = notes.trim()
                )
            )
            _toastMessages.tryEmit("Saved substrate profile '${name.trim()}'")
        }
    }

    fun deleteSubstrateProfile(id: Long) {
        viewModelScope.launch {
            repository.deleteSubstrateProfile(id)
            _toastMessages.tryEmit("Deleted substrate profile")
        }
    }

    fun saveConditioningBatch(
        profileId: Long?,
        label: String,
        restDays: Int,
        amendmentNotes: String,
        notes: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.saveConditioningBatch(
                SubstrateConditioningBatchEntity(
                    profileId = profileId,
                    label = label.trim().ifBlank { "Re-amend Batch" },
                    startedAt = now,
                    targetReadyAt = now + restDays.coerceIn(1, 180) * 86_400_000L,
                    amendmentNotes = amendmentNotes.trim(),
                    notes = notes.trim()
                )
            )
            _toastMessages.tryEmit("Tracking substrate conditioning batch")
        }
    }

    fun toggleConditioningCompleted(batch: SubstrateConditioningBatchEntity) {
        viewModelScope.launch {
            repository.toggleConditioningCompleted(batch)
            _toastMessages.tryEmit(if (batch.isCompleted) "Reopened batch" else "${batch.label} ready for use")
        }
    }

    fun deleteConditioningBatch(id: Long) {
        viewModelScope.launch {
            repository.deleteConditioningBatch(id)
        }
    }

    // Grow Cost & Yield ROI Tracker (with Capital Equipment Amortization)
    fun addExpense(
        plantId: Long?,
        tentId: Long?,
        category: ExpenseCategory,
        amount: Double,
        description: String,
        isCapitalEquipment: Boolean = false,
        amortizeGrows: Int = 1
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            repository.addExpense(
                GrowExpenseEntity(
                    plantId = plantId,
                    tentId = tentId,
                    category = category,
                    amount = amount,
                    description = description.trim(),
                    incurredAt = System.currentTimeMillis(),
                    isCapitalEquipment = isCapitalEquipment,
                    amortizeGrows = if (isCapitalEquipment) amortizeGrows.coerceIn(1, 50) else 1
                )
            )
            _toastMessages.tryEmit("Expense logged (${category.label})")
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
            _toastMessages.tryEmit("Expense removed")
        }
    }

    // AI — Hands-Free Voice Log Recording & Structured Parsing
    fun startVoiceLogCapture() {
        if (isRecordingClip.get()) return
        voiceRecordingJob?.cancel()
        isRecordingClip.set(true)
        _parsedVoiceLog.value = null
        _liveVoiceState.value = LiveVoiceState.RecordingForParse

        voiceRecordingJob = viewModelScope.launch {
            try {
                val wav = aiService.recordShortWavClip { isRecordingClip.get() }
                if (wav.size <= 44) {
                    _liveVoiceState.value = LiveVoiceState.Error("No audio captured. Hold or tap again to speak.")
                    return@launch
                }
                _liveVoiceState.value = LiveVoiceState.Parsing
                val parsed = aiService.parseAudioLog(wav)
                _parsedVoiceLog.value = parsed
                _liveVoiceState.value = LiveVoiceState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice parse timed out", e)
                _liveVoiceState.value = LiveVoiceState.Error("Voice parsing timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice capture/parse failed", e)
                _liveVoiceState.value = LiveVoiceState.Error(e.localizedMessage ?: "Voice parsing failed.")
            } finally {
                isRecordingClip.set(false)
            }
        }
    }

    fun stopVoiceLogCaptureAndParse() {
        isRecordingClip.set(false)
    }

    fun parseTypedVoiceNote(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _liveVoiceState.value = LiveVoiceState.Parsing
            try {
                val parsed = aiService.parseTextLog(text)
                _parsedVoiceLog.value = parsed
                _liveVoiceState.value = LiveVoiceState.Idle
            } catch (e: TimeoutCancellationException) {
                _liveVoiceState.value = LiveVoiceState.Error("Parsing timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Text log parse failed", e)
                _liveVoiceState.value = LiveVoiceState.Error(e.localizedMessage ?: "Failed to parse note.")
            }
        }
    }

    fun clearParsedVoiceLog() {
        _parsedVoiceLog.value = null
        if (_liveVoiceState.value is LiveVoiceState.Error) {
            _liveVoiceState.value = LiveVoiceState.Idle
        }
    }

    // AI — Gemini Live Real-Time Voice Conversation
    fun toggleLiveVoiceConversation() {
        when (_liveVoiceState.value) {
            LiveVoiceState.ConnectedListening, LiveVoiceState.Connecting -> stopLiveConversation()
            else -> startLiveConversation()
        }
    }

    private fun startLiveConversation() {
        viewModelScope.launch {
            _liveVoiceState.value = LiveVoiceState.Connecting
            try {
                aiService.startLiveVoiceConversation()
                _liveVoiceState.value = LiveVoiceState.ConnectedListening
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live API connection timed out", e)
                _liveVoiceState.value = LiveVoiceState.Error("Live voice connection timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live API error", e)
                _liveVoiceState.value = LiveVoiceState.Error(e.localizedMessage ?: "Could not start Live voice session.")
            }
        }
    }

    fun stopLiveConversation() {
        viewModelScope.launch {
            aiService.stopLiveVoiceConversation()
            _liveVoiceState.value = LiveVoiceState.Idle
        }
    }

    override fun onCleared() {
        super.onCleared()
        isRecordingClip.set(false)
        voiceRecordingJob?.cancel()
    }

    // Backup & Export
    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val payload = repository.exportAllAsJson()
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output file")
            }.onSuccess {
                _toastMessages.emit("JSON backup exported")
            }.onFailure {
                _toastMessages.emit("Export failed: ${it.message}")
            }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csv = repository.exportLogsAsCsv()
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output file")
            }.onSuccess {
                _toastMessages.emit("CSV logs exported")
            }.onFailure {
                _toastMessages.emit("CSV export failed: ${it.message}")
            }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val content = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader().readText()
                } ?: error("Cannot read backup file")
                repository.importFromJson(content).getOrThrow()
            }.onSuccess { count ->
                ReminderScheduler.triggerImmediateCheck(appContext)
                _toastMessages.emit("Restored $count plants from backup")
            }.onFailure {
                _toastMessages.emit("Restore failed: ${it.message}")
            }
        }
    }

    fun factoryReset() {
        viewModelScope.launch {
            runCatching {
                aiService.stopLiveVoiceConversation()
                isRecordingClip.set(false)
                voiceRecordingJob?.cancel()
                repository.factoryResetAllData()
                prefsRepository.resetToDefaults()
                selectedTentFilter.value = null
                _strainLookupState.value = AiLookupState.Idle
                _diagnosticLookupState.value = AiLookupState.Idle
                _leafDoctorState.value = AiLookupState.Idle
                _trichomeState.value = AiLookupState.Idle
                _liveVoiceState.value = LiveVoiceState.Idle
                _parsedVoiceLog.value = null
            }.onSuccess {
                _toastMessages.emit("App reset to factory defaults")
            }.onFailure {
                _toastMessages.emit("Reset failed: ${it.message}")
            }
        }
    }

    companion object {
        fun provideFactory(app: CanopyLogApp): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GrowViewModel(
                        appContext = app,
                        repository = app.repository,
                        prefsRepository = app.preferencesRepository,
                        aiService = app.aiService
                    ) as T
                }
            }
    }
}
