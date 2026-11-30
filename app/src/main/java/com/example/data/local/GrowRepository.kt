package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.model.CareHealthLogEntity
import com.example.data.model.CuringBatchEntity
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
import com.example.data.model.TrainingAndCareType
import com.example.data.model.WaterSource
import com.example.domain.GrowScienceMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GrowRepository(
    private val context: Context,
    private val dao: GrowDao
) {
    val tents: Flow<List<GrowTentEntity>> = dao.observeTents()
    val plants: Flow<List<PlantEntity>> = dao.observePlants()
    val allFeedingLogs: Flow<List<FeedingLogEntity>> = dao.observeAllFeedingLogs()
    val allEnvironmentLogs: Flow<List<EnvironmentLogEntity>> = dao.observeAllEnvironmentLogs()
    val allCareHealthLogs: Flow<List<CareHealthLogEntity>> = dao.observeAllCareHealthLogs()
    val allPhotos: Flow<List<PlantPhotoEntity>> = dao.observeAllPhotos()
    val allHarvestRecords: Flow<List<HarvestRecordEntity>> = dao.observeAllHarvestRecords()
    val reminders: Flow<List<GrowReminderEntity>> = dao.observeReminders()
    val recipes: Flow<List<NutrientRecipeEntity>> = dao.observeRecipes()
    val phaseTargetOverrides: Flow<List<PhaseTargetOverrideEntity>> = dao.observePhaseTargetOverrides()
    val curingBatches: Flow<List<CuringBatchEntity>> = dao.observeCuringBatches()
    val expenses: Flow<List<GrowExpenseEntity>> = dao.observeExpenses()
    val feedRecipes: Flow<List<FeedRecipeEntity>> = dao.observeFeedRecipes()
    val feedRecipeSteps: Flow<List<FeedRecipeStepEntity>> = dao.observeAllFeedRecipeSteps()
    val reservoirs: Flow<List<ReservoirEntity>> = dao.observeReservoirs()
    val phDosingLogs: Flow<List<PhDosingLogEntity>> = dao.observePhDosingLogs()
    val substrateProfiles: Flow<List<SubstrateProfileEntity>> = dao.observeSubstrateProfiles()
    val conditioningBatches: Flow<List<SubstrateConditioningBatchEntity>> = dao.observeConditioningBatches()

    fun observePlant(plantId: Long): Flow<PlantEntity?> = dao.observePlant(plantId)
    fun observeTransitions(plantId: Long): Flow<List<PhaseTransitionEntity>> = dao.observePhaseTransitions(plantId)
    fun observeFeedingLogs(plantId: Long): Flow<List<FeedingLogEntity>> = dao.observeFeedingLogs(plantId)
    fun observeEnvironmentLogs(plantId: Long): Flow<List<EnvironmentLogEntity>> = dao.observeEnvironmentLogs(plantId)
    fun observeCareHealthLogs(plantId: Long): Flow<List<CareHealthLogEntity>> = dao.observeCareHealthLogs(plantId)
    fun observePhotos(plantId: Long): Flow<List<PlantPhotoEntity>> = dao.observePhotos(plantId)
    fun observeHarvestRecord(plantId: Long): Flow<HarvestRecordEntity?> = dao.observeHarvestRecord(plantId)

    suspend fun saveTent(tent: GrowTentEntity): Long {
        return if (tent.id == 0L) dao.insertTent(tent) else {
            dao.updateTent(tent)
            tent.id
        }
    }

    suspend fun deleteTent(id: Long) = dao.deleteTent(id)

    suspend fun createPlant(plant: PlantEntity): Long {
        val id = dao.insertPlant(plant)
        dao.insertPhaseTransition(
            PhaseTransitionEntity(
                plantId = id,
                phase = plant.currentPhase,
                transitionedAt = plant.phaseChangedAt,
                notes = "Initial stage logged"
            )
        )
        return id
    }

    suspend fun updatePlant(plant: PlantEntity) = dao.updatePlant(plant)

    suspend fun deletePlant(plantId: Long) = dao.deletePlant(plantId)

    suspend fun transitionPlantPhase(plant: PlantEntity, newPhase: GrowthPhase, notes: String = "") {
        val now = System.currentTimeMillis()
        dao.updatePlant(plant.copy(currentPhase = newPhase, phaseChangedAt = now))
        dao.insertPhaseTransition(
            PhaseTransitionEntity(
                plantId = plant.id,
                phase = newPhase,
                transitionedAt = now,
                notes = notes.ifBlank { "Transitioned to ${newPhase.label}" }
            )
        )
    }

    suspend fun logFeeding(log: FeedingLogEntity): Long = dao.insertFeedingLog(log)

    suspend fun logFeedingBatchToTent(tentId: Long, template: FeedingLogEntity): Int {
        val activePlants = dao.getActivePlantsInTent(tentId)
        if (activePlants.isEmpty()) return 0
        val perPlantVolume = (template.waterVolumeLiters / activePlants.size.toDouble()).coerceAtLeast(0.05)
        activePlants.forEach { plant ->
            dao.insertFeedingLog(
                template.copy(
                    id = 0L,
                    plantId = plant.id,
                    waterVolumeLiters = perPlantVolume
                )
            )
        }
        return activePlants.size
    }

    suspend fun deleteFeedingLog(id: Long) = dao.deleteFeedingLog(id)

    suspend fun logEnvironment(log: EnvironmentLogEntity): Long = dao.insertEnvironmentLog(log)

    suspend fun logEnvironmentBatchToTent(tentId: Long, template: EnvironmentLogEntity): Int {
        val activePlants = dao.getActivePlantsInTent(tentId)
        if (activePlants.isEmpty()) {
            // Still record a tent-level environment log when the grow space has no plants yet
            dao.insertEnvironmentLog(
                template.copy(
                    id = 0L,
                    plantId = null,
                    tentId = tentId
                )
            )
            return 0
        }
        activePlants.forEach { plant ->
            dao.insertEnvironmentLog(
                template.copy(
                    id = 0L,
                    plantId = plant.id,
                    tentId = tentId
                )
            )
        }
        return activePlants.size
    }

    suspend fun deleteEnvironmentLog(id: Long) = dao.deleteEnvironmentLog(id)

    suspend fun logCareOrHealth(log: CareHealthLogEntity): Long = dao.insertCareHealthLog(log)

    suspend fun logCareBatchToTent(tentId: Long, template: CareHealthLogEntity): Int {
        val activePlants = dao.getActivePlantsInTent(tentId)
        if (activePlants.isEmpty()) return 0
        activePlants.forEach { plant ->
            dao.insertCareHealthLog(template.copy(id = 0L, plantId = plant.id))
        }
        return activePlants.size
    }

    suspend fun deleteCareHealthLog(id: Long) = dao.deleteCareHealthLog(id)

    suspend fun addPlantPhotoFromUri(plant: PlantEntity, uri: Uri, caption: String): PlantPhotoEntity? =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "plant_photos").apply { mkdirs() }
            val now = System.currentTimeMillis()
            val file = File(dir, "plant_${plant.id}_$now.jpg")
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied) return@withContext null

            val ageDays = GrowScienceMath.computeAgeDays(plant.plantedAt, now)
            val entity = PlantPhotoEntity(
                plantId = plant.id,
                filePath = file.absolutePath,
                capturedAt = now,
                ageDaysAtCapture = ageDays,
                phaseAtCapture = plant.currentPhase,
                caption = caption
            )
            val id = dao.insertPhoto(entity)
            entity.copy(id = id)
        }

    suspend fun deletePhoto(photo: PlantPhotoEntity) {
        withContext(Dispatchers.IO) {
            runCatching { File(photo.filePath).delete() }
        }
        dao.deletePhoto(photo.id)
    }

    suspend fun saveHarvestRecord(record: HarvestRecordEntity) {
        dao.upsertHarvestRecord(record)
    }

    suspend fun saveReminder(reminder: GrowReminderEntity): Long = dao.insertReminder(reminder)

    suspend fun completeReminder(reminder: GrowReminderEntity) {
        val now = System.currentTimeMillis()
        dao.updateReminder(reminder.copy(isCompleted = true, completedAt = now))
        if (reminder.repeatIntervalDays > 0) {
            val nextDue = maxOf(now, reminder.dueAt) + reminder.repeatIntervalDays * 86_400_000L
            dao.insertReminder(
                reminder.copy(
                    id = 0,
                    dueAt = nextDue,
                    isCompleted = false,
                    completedAt = null,
                    lastNotifiedAt = null
                )
            )
        }
    }

    suspend fun reopenReminder(reminder: GrowReminderEntity) {
        dao.updateReminder(reminder.copy(isCompleted = false, completedAt = null))
    }

    suspend fun deleteReminder(id: Long) = dao.deleteReminder(id)

    suspend fun saveRecipe(recipe: NutrientRecipeEntity): Long = dao.upsertRecipe(recipe)
    suspend fun deleteRecipe(id: Long) = dao.deleteRecipe(id)

    suspend fun savePhaseTargetOverride(override: PhaseTargetOverrideEntity) =
        dao.upsertPhaseTargetOverride(override)

    suspend fun resetPhaseTargetOverride(phase: GrowthPhase) =
        dao.deletePhaseTargetOverride(phase)

    suspend fun getDueIncompleteReminders(cutoffMillis: Long): List<GrowReminderEntity> =
        dao.getDueIncompleteReminders(cutoffMillis)

    suspend fun markReminderNotified(reminder: GrowReminderEntity, timestamp: Long) {
        dao.updateReminder(reminder.copy(lastNotifiedAt = timestamp))
    }

    suspend fun getPlantOnce(plantId: Long): PlantEntity? = dao.getPlantOnce(plantId)

    // Curing & Drying Batches
    suspend fun saveCuringBatch(batch: CuringBatchEntity): Long = dao.upsertCuringBatch(batch)

    suspend fun logCuringBurp(
        batch: CuringBatchEntity,
        humidityPct: Double?,
        openTimerMinutes: Int? = null
    ) {
        val now = System.currentTimeMillis()
        val timerEnd = openTimerMinutes?.takeIf { it > 0 }?.let { now + it * 60_000L }
        dao.upsertCuringBatch(
            batch.copy(
                lastBurpedAt = now,
                burpCount = batch.burpCount + 1,
                currentHumidityPct = humidityPct ?: batch.currentHumidityPct,
                openTimerEndAt = timerEnd
            )
        )
    }

    suspend fun clearCuringOpenTimer(batch: CuringBatchEntity) {
        dao.upsertCuringBatch(batch.copy(openTimerEndAt = null))
    }

    suspend fun toggleCuringCompleted(batch: CuringBatchEntity) {
        dao.upsertCuringBatch(batch.copy(isCompleted = !batch.isCompleted, openTimerEndAt = null))
    }

    suspend fun deleteCuringBatch(id: Long) = dao.deleteCuringBatch(id)

    suspend fun getDueCuringBatchesOnce(nowMillis: Long): List<CuringBatchEntity> {
        return dao.getAllCuringBatchesOnce().filter { batch ->
            !batch.isCompleted && (nowMillis - batch.lastBurpedAt) >= batch.burpIntervalHours * 3_600_000L
        }
    }

    // Grow Expenses
    suspend fun addExpense(expense: GrowExpenseEntity): Long = dao.insertExpense(expense)
    suspend fun deleteExpense(id: Long) = dao.deleteExpense(id)

    // Feed Recipes & Ordered Steps
    suspend fun saveFeedRecipeWithSteps(
        recipe: FeedRecipeEntity,
        steps: List<FeedRecipeStepEntity>
    ): Long {
        val recipeId = dao.upsertFeedRecipe(recipe)
        dao.deleteFeedRecipeStepsForRecipe(recipeId)
        steps.forEachIndexed { idx, step ->
            if (step.productName.isNotBlank()) {
                dao.insertFeedRecipeStep(
                    step.copy(
                        id = 0L,
                        recipeId = recipeId,
                        sortOrder = idx
                    )
                )
            }
        }
        return recipeId
    }

    suspend fun deleteFeedRecipe(id: Long) = dao.deleteFeedRecipe(id)

    // Active Reservoirs
    suspend fun saveReservoir(reservoir: ReservoirEntity): Long = dao.upsertReservoir(reservoir)
    suspend fun deleteReservoir(id: Long) = dao.deleteReservoir(id)

    suspend fun checkReservoirDrift(reservoir: ReservoirEntity, currentPh: Double) {
        dao.upsertReservoir(
            reservoir.copy(
                lastCheckedPh = currentPh,
                lastCheckedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markReservoirFlushed(reservoir: ReservoirEntity) {
        dao.upsertReservoir(reservoir.copy(lastFlushedAt = System.currentTimeMillis()))
    }

    suspend fun getDueReservoirFlushesOnce(nowMillis: Long): List<ReservoirEntity> {
        return dao.getAllReservoirsOnce().filter { res ->
            res.flushIntervalDays > 0 &&
                (nowMillis - res.lastFlushedAt) >= res.flushIntervalDays * 86_400_000L
        }
    }

    suspend fun logReservoirMixToSpace(
        reservoir: ReservoirEntity,
        recipeName: String,
        additivesSummary: String
    ): Int {
        val tentId = reservoir.tentId ?: return 0
        val template = FeedingLogEntity(
            plantId = 0L,
            loggedAt = System.currentTimeMillis(),
            waterVolumeLiters = reservoir.capacityLiters,
            nutrientBrand = recipeName.ifBlank { reservoir.label },
            additivesSummary = additivesSummary,
            inputPh = reservoir.lastCheckedPh ?: reservoir.initialPh,
            inputEc = reservoir.initialEc,
            isFlush = false,
            notes = "Logged from reservoir '${reservoir.label}' (${reservoir.waterSource.label})",
            reservoirId = reservoir.id
        )
        return logFeedingBatchToTent(tentId, template)
    }

    // pH Dosing Logs
    suspend fun logPhDose(log: PhDosingLogEntity): Long = dao.insertPhDosingLog(log)
    suspend fun deletePhDosingLog(id: Long) = dao.deletePhDosingLog(id)

    // Substrate Profiles & Conditioning Batches
    suspend fun saveSubstrateProfile(profile: SubstrateProfileEntity): Long =
        dao.upsertSubstrateProfile(profile)

    suspend fun deleteSubstrateProfile(id: Long) = dao.deleteSubstrateProfile(id)

    suspend fun saveConditioningBatch(batch: SubstrateConditioningBatchEntity): Long =
        dao.upsertConditioningBatch(batch)

    suspend fun toggleConditioningCompleted(batch: SubstrateConditioningBatchEntity) {
        dao.upsertConditioningBatch(batch.copy(isCompleted = !batch.isCompleted))
    }

    suspend fun deleteConditioningBatch(id: Long) = dao.deleteConditioningBatch(id)

    suspend fun factoryResetAllData() = withContext(Dispatchers.IO) {
        val photoDir = File(context.filesDir, "plant_photos")
        if (photoDir.exists()) {
            photoDir.deleteRecursively()
        }
        dao.clearConditioningBatches()
        dao.clearSubstrateProfiles()
        dao.clearPhDosingLogs()
        dao.clearReservoirs()
        dao.clearFeedRecipeSteps()
        dao.clearFeedRecipes()
        dao.clearExpenses()
        dao.clearCuringBatches()
        dao.clearReminders()
        dao.clearHarvestRecords()
        dao.clearPhotos()
        dao.clearCareHealthLogs()
        dao.clearEnvironmentLogs()
        dao.clearFeedingLogs()
        dao.clearTransitions()
        dao.clearPlants()
        dao.clearTents()
        dao.clearRecipes()
        dao.clearPhaseTargetOverrides()
    }

    suspend fun exportAllAsJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("schemaVersion", 3)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("tents", JSONArray().apply {
            dao.getAllTentsOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("dimensionsLabel", t.dimensionsLabel)
                    put("lightWattage", t.lightWattage)
                    put("defaultSubstrate", t.defaultSubstrate.name)
                    put("lightSchedule", t.lightSchedule)
                    put("createdAt", t.createdAt)
                    put("substrateProfileId", t.substrateProfileId)
                })
            }
        })

        root.put("plants", JSONArray().apply {
            dao.getAllPlantsOnce().forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("tentId", p.tentId)
                    put("name", p.name)
                    put("strainName", p.strainName)
                    put("breeder", p.breeder)
                    put("genetics", p.genetics.name)
                    put("photoperiodType", p.photoperiodType.name)
                    put("origin", p.origin.name)
                    put("substrate", p.substrate.name)
                    put("customSubstrateLabel", p.customSubstrateLabel)
                    put("expectedFloweringWeeks", p.expectedFloweringWeeks)
                    put("plantedAt", p.plantedAt)
                    put("currentPhase", p.currentPhase.name)
                    put("phaseChangedAt", p.phaseChangedAt)
                    put("notes", p.notes)
                    put("isArchived", p.isArchived)
                    put("substrateProfileId", p.substrateProfileId)
                })
            }
        })

        root.put("recipes", JSONArray().apply {
            dao.getAllRecipesOnce().forEach { r ->
                put(JSONObject().apply {
                    put("name", r.name)
                    put("nutrientBrand", r.nutrientBrand)
                    put("additivesJson", r.additivesJson)
                    put("phAdjustDirection", r.phAdjustDirection)
                    put("phAdjustMlPerLiter", r.phAdjustMlPerLiter)
                    put("targetPh", r.targetPh)
                    put("targetEc", r.targetEc)
                    put("notes", r.notes)
                })
            }
        })

        root.put("phaseOverrides", JSONArray().apply {
            dao.getAllPhaseTargetOverridesOnce().forEach { o ->
                put(JSONObject().apply {
                    put("phase", o.phase.name)
                    put("phMin", o.phMin)
                    put("phMax", o.phMax)
                    put("ecMin", o.ecMin)
                    put("ecMax", o.ecMax)
                    put("vpdMin", o.vpdMin)
                    put("vpdMax", o.vpdMax)
                })
            }
        })

        root.put("transitions", JSONArray().apply {
            dao.getAllTransitionsOnce().forEach { tr ->
                put(JSONObject().apply {
                    put("plantId", tr.plantId)
                    put("phase", tr.phase.name)
                    put("transitionedAt", tr.transitionedAt)
                    put("notes", tr.notes)
                })
            }
        })

        root.put("feedingLogs", JSONArray().apply {
            dao.getAllFeedingLogsOnce().forEach { f ->
                put(JSONObject().apply {
                    put("plantId", f.plantId)
                    put("loggedAt", f.loggedAt)
                    put("waterVolumeLiters", f.waterVolumeLiters)
                    put("nutrientBrand", f.nutrientBrand)
                    put("additivesSummary", f.additivesSummary)
                    put("inputPh", f.inputPh)
                    put("runoffPh", f.runoffPh)
                    put("inputEc", f.inputEc)
                    put("runoffEc", f.runoffEc)
                    put("inputPpm", f.inputPpm)
                    put("runoffPpm", f.runoffPpm)
                    put("isFlush", f.isFlush)
                    put("notes", f.notes)
                    put("reservoirId", f.reservoirId)
                })
            }
        })

        root.put("environmentLogs", JSONArray().apply {
            dao.getAllEnvironmentLogsOnce().forEach { e ->
                put(JSONObject().apply {
                    put("plantId", e.plantId)
                    put("tentId", e.tentId)
                    put("loggedAt", e.loggedAt)
                    put("tempCelsius", e.tempCelsius)
                    put("humidityPct", e.humidityPct)
                    put("vpdKpa", e.vpdKpa)
                    put("co2Ppm", e.co2Ppm)
                    put("lightSchedule", e.lightSchedule)
                    put("lightDistanceCm", e.lightDistanceCm)
                    put("ppfd", e.ppfd)
                    put("dli", e.dli)
                    put("notes", e.notes)
                })
            }
        })

        root.put("careHealthLogs", JSONArray().apply {
            dao.getAllCareHealthLogsOnce().forEach { c ->
                put(JSONObject().apply {
                    put("plantId", c.plantId)
                    put("loggedAt", c.loggedAt)
                    put("isHealthIssue", c.isHealthIssue)
                    put("trainingType", c.trainingType?.name)
                    put("customActionLabel", c.customActionLabel)
                    put("healthIssueType", c.healthIssueType.name)
                    put("severity", c.severity)
                    put("treatmentNotes", c.treatmentNotes)
                })
            }
        })

        root.put("harvestRecords", JSONArray().apply {
            dao.getAllHarvestRecordsOnce().forEach { h ->
                put(JSONObject().apply {
                    put("plantId", h.plantId)
                    put("harvestedAt", h.harvestedAt)
                    put("clearPct", h.clearPct)
                    put("cloudyPct", h.cloudyPct)
                    put("amberPct", h.amberPct)
                    put("wetTrimGrams", h.wetTrimGrams)
                    put("dryYieldGrams", h.dryYieldGrams)
                    put("lightWattage", h.lightWattage)
                    put("curingHumidityPct", h.curingHumidityPct)
                    put("notes", h.notes)
                })
            }
        })

        root.put("reminders", JSONArray().apply {
            dao.getAllRemindersOnce().forEach { r ->
                put(JSONObject().apply {
                    put("plantId", r.plantId)
                    put("type", r.type.name)
                    put("title", r.title)
                    put("notes", r.notes)
                    put("dueAt", r.dueAt)
                    put("repeatIntervalDays", r.repeatIntervalDays)
                    put("isCompleted", r.isCompleted)
                    put("completedAt", r.completedAt)
                })
            }
        })

        root.put("curingBatches", JSONArray().apply {
            dao.getAllCuringBatchesOnce().forEach { c ->
                put(JSONObject().apply {
                    put("plantId", c.plantId)
                    put("label", c.label)
                    put("strainName", c.strainName)
                    put("startedAt", c.startedAt)
                    put("burpIntervalHours", c.burpIntervalHours)
                    put("lastBurpedAt", c.lastBurpedAt)
                    put("burpCount", c.burpCount)
                    put("currentHumidityPct", c.currentHumidityPct)
                    put("targetMinHumidityPct", c.targetMinHumidityPct)
                    put("targetMaxHumidityPct", c.targetMaxHumidityPct)
                    put("openTimerEndAt", c.openTimerEndAt)
                    put("isCompleted", c.isCompleted)
                    put("notes", c.notes)
                })
            }
        })

        root.put("expenses", JSONArray().apply {
            dao.getAllExpensesOnce().forEach { ex ->
                put(JSONObject().apply {
                    put("plantId", ex.plantId)
                    put("tentId", ex.tentId)
                    put("category", ex.category.name)
                    put("amount", ex.amount)
                    put("description", ex.description)
                    put("incurredAt", ex.incurredAt)
                    put("isCapitalEquipment", ex.isCapitalEquipment)
                    put("amortizeGrows", ex.amortizeGrows)
                })
            }
        })

        root.put("feedRecipes", JSONArray().apply {
            dao.getAllFeedRecipesOnce().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("stageTag", r.stageTag)
                    put("unitMode", r.unitMode.name)
                    put("notes", r.notes)
                    put("createdAt", r.createdAt)
                })
            }
        })

        root.put("feedRecipeSteps", JSONArray().apply {
            dao.getAllFeedRecipeStepsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("recipeId", s.recipeId)
                    put("sortOrder", s.sortOrder)
                    put("productName", s.productName)
                    put("dosePerUnit", s.dosePerUnit)
                    put("mixNote", s.mixNote)
                })
            }
        })

        root.put("reservoirs", JSONArray().apply {
            dao.getAllReservoirsOnce().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("tentId", r.tentId)
                    put("label", r.label)
                    put("capacityLiters", r.capacityLiters)
                    put("waterSource", r.waterSource.name)
                    put("activeRecipeId", r.activeRecipeId)
                    put("filledAt", r.filledAt)
                    put("initialPh", r.initialPh)
                    put("initialEc", r.initialEc)
                    put("lastCheckedPh", r.lastCheckedPh)
                    put("lastCheckedAt", r.lastCheckedAt)
                    put("flushIntervalDays", r.flushIntervalDays)
                    put("lastFlushedAt", r.lastFlushedAt)
                    put("notes", r.notes)
                })
            }
        })

        root.put("phDosingLogs", JSONArray().apply {
            dao.getAllPhDosingLogsOnce().forEach { p ->
                put(JSONObject().apply {
                    put("waterSource", p.waterSource.name)
                    put("direction", p.direction.name)
                    put("stockLabel", p.stockLabel)
                    put("volumeLiters", p.volumeLiters)
                    put("startPh", p.startPh)
                    put("endPh", p.endPh)
                    put("doseMl", p.doseMl)
                    put("loggedAt", p.loggedAt)
                })
            }
        })

        root.put("substrateProfiles", JSONArray().apply {
            dao.getAllSubstrateProfilesOnce().forEach { sp ->
                put(JSONObject().apply {
                    put("id", sp.id)
                    put("name", sp.name)
                    put("mediumType", sp.mediumType.name)
                    put("componentsJson", sp.componentsJson)
                    put("amendmentsJson", sp.amendmentsJson)
                    put("targetPhMin", sp.targetPhMin)
                    put("targetPhMax", sp.targetPhMax)
                    put("ecGuidance", sp.ecGuidance)
                    put("notes", sp.notes)
                    put("createdAt", sp.createdAt)
                })
            }
        })

        root.put("conditioningBatches", JSONArray().apply {
            dao.getAllConditioningBatchesOnce().forEach { cb ->
                put(JSONObject().apply {
                    put("profileId", cb.profileId)
                    put("label", cb.label)
                    put("startedAt", cb.startedAt)
                    put("targetReadyAt", cb.targetReadyAt)
                    put("amendmentNotes", cb.amendmentNotes)
                    put("isCompleted", cb.isCompleted)
                    put("notes", cb.notes)
                })
            }
        })

        root.toString(2)
    }

    suspend fun importFromJson(jsonString: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            val plantsJson = root.getJSONArray("plants")

            dao.clearConditioningBatches()
            dao.clearSubstrateProfiles()
            dao.clearPhDosingLogs()
            dao.clearReservoirs()
            dao.clearFeedRecipeSteps()
            dao.clearFeedRecipes()
            dao.clearExpenses()
            dao.clearCuringBatches()
            dao.clearReminders()
            dao.clearHarvestRecords()
            dao.clearPhotos()
            dao.clearCareHealthLogs()
            dao.clearEnvironmentLogs()
            dao.clearFeedingLogs()
            dao.clearTransitions()
            dao.clearPlants()
            dao.clearTents()
            dao.clearRecipes()
            dao.clearPhaseTargetOverrides()

            val substrateProfileIdMap = mutableMapOf<Long, Long>()
            val profilesJson = root.optJSONArray("substrateProfiles") ?: JSONArray()
            for (i in 0 until profilesJson.length()) {
                val obj = profilesJson.getJSONObject(i)
                val oldId = obj.optLong("id", 0L)
                val newId = dao.upsertSubstrateProfile(
                    SubstrateProfileEntity(
                        name = obj.getString("name"),
                        mediumType = runCatching { SubstrateMediumType.valueOf(obj.getString("mediumType")) }.getOrDefault(SubstrateMediumType.COCO_PERLITE),
                        componentsJson = obj.optString("componentsJson", "[]"),
                        amendmentsJson = obj.optString("amendmentsJson", "[]"),
                        targetPhMin = obj.optDouble("targetPhMin", 5.7),
                        targetPhMax = obj.optDouble("targetPhMax", 6.2),
                        ecGuidance = obj.optString("ecGuidance", ""),
                        notes = obj.optString("notes", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                if (oldId > 0L) substrateProfileIdMap[oldId] = newId
            }

            val tentIdMap = mutableMapOf<Long, Long>()
            val tentsJson = root.optJSONArray("tents") ?: JSONArray()
            for (i in 0 until tentsJson.length()) {
                val obj = tentsJson.getJSONObject(i)
                val oldId = obj.getLong("id")
                val newId = dao.insertTent(
                    GrowTentEntity(
                        name = obj.getString("name"),
                        dimensionsLabel = obj.optString("dimensionsLabel", "120×120×200 cm"),
                        lightWattage = obj.optInt("lightWattage", 480),
                        defaultSubstrate = SubstrateType.valueOf(obj.optString("defaultSubstrate", SubstrateType.SOIL.name)),
                        lightSchedule = obj.optString("lightSchedule", "18/6"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        substrateProfileId = if (obj.isNull("substrateProfileId")) null else substrateProfileIdMap[obj.optLong("substrateProfileId")]
                    )
                )
                tentIdMap[oldId] = newId
            }

            val recipesJson = root.optJSONArray("recipes") ?: JSONArray()
            for (i in 0 until recipesJson.length()) {
                val obj = recipesJson.getJSONObject(i)
                dao.upsertRecipe(
                    NutrientRecipeEntity(
                        name = obj.getString("name"),
                        nutrientBrand = obj.optString("nutrientBrand", ""),
                        additivesJson = obj.optString("additivesJson", "[]"),
                        phAdjustDirection = obj.optString("phAdjustDirection", "pH Down"),
                        phAdjustMlPerLiter = obj.optDouble("phAdjustMlPerLiter", 0.0),
                        targetPh = if (obj.isNull("targetPh")) null else obj.optDouble("targetPh"),
                        targetEc = if (obj.isNull("targetEc")) null else obj.optDouble("targetEc"),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            val overridesJson = root.optJSONArray("phaseOverrides") ?: JSONArray()
            for (i in 0 until overridesJson.length()) {
                val obj = overridesJson.getJSONObject(i)
                dao.upsertPhaseTargetOverride(
                    PhaseTargetOverrideEntity(
                        phase = GrowthPhase.valueOf(obj.getString("phase")),
                        phMin = obj.getDouble("phMin"),
                        phMax = obj.getDouble("phMax"),
                        ecMin = obj.getDouble("ecMin"),
                        ecMax = obj.getDouble("ecMax"),
                        vpdMin = obj.getDouble("vpdMin"),
                        vpdMax = obj.getDouble("vpdMax")
                    )
                )
            }

            val plantIdMap = mutableMapOf<Long, Long>()
            for (i in 0 until plantsJson.length()) {
                val obj = plantsJson.getJSONObject(i)
                val oldId = obj.getLong("id")
                val oldTentId = if (obj.isNull("tentId")) null else obj.getLong("tentId")
                val newId = dao.insertPlant(
                    PlantEntity(
                        tentId = oldTentId?.let { tentIdMap[it] },
                        name = obj.getString("name"),
                        strainName = obj.getString("strainName"),
                        breeder = obj.optString("breeder", ""),
                        genetics = PlantGenetics.valueOf(obj.getString("genetics")),
                        photoperiodType = PhotoperiodType.valueOf(obj.getString("photoperiodType")),
                        origin = PlantOrigin.valueOf(obj.getString("origin")),
                        substrate = SubstrateType.valueOf(obj.getString("substrate")),
                        customSubstrateLabel = obj.optString("customSubstrateLabel", ""),
                        expectedFloweringWeeks = if (obj.isNull("expectedFloweringWeeks")) null else obj.optInt("expectedFloweringWeeks"),
                        plantedAt = obj.getLong("plantedAt"),
                        currentPhase = GrowthPhase.valueOf(obj.getString("currentPhase")),
                        phaseChangedAt = obj.getLong("phaseChangedAt"),
                        notes = obj.optString("notes", ""),
                        isArchived = obj.optBoolean("isArchived", false),
                        substrateProfileId = if (obj.isNull("substrateProfileId")) null else substrateProfileIdMap[obj.optLong("substrateProfileId")]
                    )
                )
                plantIdMap[oldId] = newId
            }

            val transitionsJson = root.optJSONArray("transitions") ?: JSONArray()
            for (i in 0 until transitionsJson.length()) {
                val obj = transitionsJson.getJSONObject(i)
                val mappedPlantId = plantIdMap[obj.getLong("plantId")] ?: continue
                dao.insertPhaseTransition(
                    PhaseTransitionEntity(
                        plantId = mappedPlantId,
                        phase = GrowthPhase.valueOf(obj.getString("phase")),
                        transitionedAt = obj.getLong("transitionedAt"),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            val feedingJson = root.optJSONArray("feedingLogs") ?: JSONArray()
            for (i in 0 until feedingJson.length()) {
                val obj = feedingJson.getJSONObject(i)
                val mappedPlantId = plantIdMap[obj.getLong("plantId")] ?: continue
                dao.insertFeedingLog(
                    FeedingLogEntity(
                        plantId = mappedPlantId,
                        loggedAt = obj.getLong("loggedAt"),
                        waterVolumeLiters = obj.getDouble("waterVolumeLiters"),
                        nutrientBrand = obj.optString("nutrientBrand", ""),
                        additivesSummary = obj.optString("additivesSummary", ""),
                        inputPh = if (obj.isNull("inputPh")) null else obj.getDouble("inputPh"),
                        runoffPh = if (obj.isNull("runoffPh")) null else obj.getDouble("runoffPh"),
                        inputEc = if (obj.isNull("inputEc")) null else obj.getDouble("inputEc"),
                        runoffEc = if (obj.isNull("runoffEc")) null else obj.getDouble("runoffEc"),
                        inputPpm = if (obj.isNull("inputPpm")) null else obj.getInt("inputPpm"),
                        runoffPpm = if (obj.isNull("runoffPpm")) null else obj.getInt("runoffPpm"),
                        isFlush = obj.optBoolean("isFlush", false),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            val envJson = root.optJSONArray("environmentLogs") ?: JSONArray()
            for (i in 0 until envJson.length()) {
                val obj = envJson.getJSONObject(i)
                val mappedPlantId = if (obj.isNull("plantId")) null else plantIdMap[obj.getLong("plantId")]
                val oldTent = if (obj.isNull("tentId")) null else obj.getLong("tentId")
                dao.insertEnvironmentLog(
                    EnvironmentLogEntity(
                        plantId = mappedPlantId,
                        tentId = oldTent?.let { tentIdMap[it] },
                        loggedAt = obj.getLong("loggedAt"),
                        tempCelsius = obj.getDouble("tempCelsius"),
                        humidityPct = obj.getDouble("humidityPct"),
                        vpdKpa = obj.getDouble("vpdKpa"),
                        co2Ppm = if (obj.isNull("co2Ppm")) null else obj.getInt("co2Ppm"),
                        lightSchedule = obj.optString("lightSchedule", "18/6"),
                        lightDistanceCm = if (obj.isNull("lightDistanceCm")) null else obj.getDouble("lightDistanceCm"),
                        ppfd = if (obj.isNull("ppfd")) null else obj.getInt("ppfd"),
                        dli = if (obj.isNull("dli")) null else obj.getDouble("dli"),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            val careJson = root.optJSONArray("careHealthLogs") ?: JSONArray()
            for (i in 0 until careJson.length()) {
                val obj = careJson.getJSONObject(i)
                val mappedPlantId = plantIdMap[obj.getLong("plantId")] ?: continue
                dao.insertCareHealthLog(
                    CareHealthLogEntity(
                        plantId = mappedPlantId,
                        loggedAt = obj.getLong("loggedAt"),
                        isHealthIssue = obj.getBoolean("isHealthIssue"),
                        trainingType = if (obj.isNull("trainingType")) null else TrainingAndCareType.valueOf(obj.getString("trainingType")),
                        customActionLabel = obj.optString("customActionLabel", ""),
                        healthIssueType = HealthIssueType.valueOf(obj.optString("healthIssueType", HealthIssueType.NONE.name)),
                        severity = obj.optString("severity", "Low"),
                        treatmentNotes = obj.optString("treatmentNotes", "")
                    )
                )
            }

            val harvestJson = root.optJSONArray("harvestRecords") ?: JSONArray()
            for (i in 0 until harvestJson.length()) {
                val obj = harvestJson.getJSONObject(i)
                val mappedPlantId = plantIdMap[obj.getLong("plantId")] ?: continue
                dao.upsertHarvestRecord(
                    HarvestRecordEntity(
                        plantId = mappedPlantId,
                        harvestedAt = obj.getLong("harvestedAt"),
                        clearPct = obj.getInt("clearPct"),
                        cloudyPct = obj.getInt("cloudyPct"),
                        amberPct = obj.getInt("amberPct"),
                        wetTrimGrams = obj.getDouble("wetTrimGrams"),
                        dryYieldGrams = obj.getDouble("dryYieldGrams"),
                        lightWattage = obj.getInt("lightWattage"),
                        curingHumidityPct = if (obj.isNull("curingHumidityPct")) null else obj.getDouble("curingHumidityPct"),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            val remindersJson = root.optJSONArray("reminders") ?: JSONArray()
            for (i in 0 until remindersJson.length()) {
                val obj = remindersJson.getJSONObject(i)
                val mappedPlantId = plantIdMap[obj.getLong("plantId")] ?: continue
                dao.insertReminder(
                    GrowReminderEntity(
                        plantId = mappedPlantId,
                        type = ReminderType.valueOf(obj.getString("type")),
                        title = obj.getString("title"),
                        notes = obj.optString("notes", ""),
                        dueAt = obj.getLong("dueAt"),
                        repeatIntervalDays = obj.optInt("repeatIntervalDays", 0),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        completedAt = if (obj.isNull("completedAt")) null else obj.getLong("completedAt")
                    )
                )
            }

            val curingJson = root.optJSONArray("curingBatches") ?: JSONArray()
            for (i in 0 until curingJson.length()) {
                val obj = curingJson.getJSONObject(i)
                val mappedPlantId = if (obj.isNull("plantId")) null else plantIdMap[obj.getLong("plantId")]
                dao.upsertCuringBatch(
                    CuringBatchEntity(
                        plantId = mappedPlantId,
                        label = obj.getString("label"),
                        strainName = obj.optString("strainName", ""),
                        startedAt = obj.optLong("startedAt", System.currentTimeMillis()),
                        burpIntervalHours = obj.optInt("burpIntervalHours", 24),
                        lastBurpedAt = obj.optLong("lastBurpedAt", System.currentTimeMillis()),
                        burpCount = obj.optInt("burpCount", 0),
                        currentHumidityPct = if (obj.isNull("currentHumidityPct")) null else obj.optDouble("currentHumidityPct"),
                        targetMinHumidityPct = obj.optDouble("targetMinHumidityPct", 58.0),
                        targetMaxHumidityPct = obj.optDouble("targetMaxHumidityPct", 62.0),
                        openTimerEndAt = if (obj.isNull("openTimerEndAt")) null else obj.optLong("openTimerEndAt"),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            val expensesJson = root.optJSONArray("expenses") ?: JSONArray()
            for (i in 0 until expensesJson.length()) {
                val obj = expensesJson.getJSONObject(i)
                val mappedPlantId = if (obj.isNull("plantId")) null else plantIdMap[obj.getLong("plantId")]
                val mappedTentId = if (obj.isNull("tentId")) null else tentIdMap[obj.getLong("tentId")]
                dao.insertExpense(
                    GrowExpenseEntity(
                        plantId = mappedPlantId,
                        tentId = mappedTentId,
                        category = runCatching { ExpenseCategory.valueOf(obj.getString("category")) }.getOrDefault(ExpenseCategory.OTHER),
                        amount = obj.optDouble("amount", 0.0),
                        description = obj.optString("description", ""),
                        incurredAt = obj.optLong("incurredAt", System.currentTimeMillis()),
                        isCapitalEquipment = obj.optBoolean("isCapitalEquipment", false),
                        amortizeGrows = obj.optInt("amortizeGrows", 1).coerceAtLeast(1)
                    )
                )
            }

            val feedRecipeIdMap = mutableMapOf<Long, Long>()
            val feedRecipesJson = root.optJSONArray("feedRecipes") ?: JSONArray()
            for (i in 0 until feedRecipesJson.length()) {
                val obj = feedRecipesJson.getJSONObject(i)
                val oldId = obj.optLong("id", 0L)
                val newId = dao.upsertFeedRecipe(
                    FeedRecipeEntity(
                        name = obj.getString("name"),
                        stageTag = obj.optString("stageTag", "Veg"),
                        unitMode = runCatching { RecipeUnitMode.valueOf(obj.optString("unitMode", "ML_PER_L")) }.getOrDefault(RecipeUnitMode.ML_PER_L),
                        notes = obj.optString("notes", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                if (oldId > 0L) feedRecipeIdMap[oldId] = newId
            }

            val stepsJson = root.optJSONArray("feedRecipeSteps") ?: JSONArray()
            for (i in 0 until stepsJson.length()) {
                val obj = stepsJson.getJSONObject(i)
                val mappedRecipeId = feedRecipeIdMap[obj.optLong("recipeId")] ?: continue
                dao.insertFeedRecipeStep(
                    FeedRecipeStepEntity(
                        recipeId = mappedRecipeId,
                        sortOrder = obj.optInt("sortOrder", i),
                        productName = obj.getString("productName"),
                        dosePerUnit = obj.optDouble("dosePerUnit", 0.0),
                        mixNote = obj.optString("mixNote", "")
                    )
                )
            }

            val reservoirsJson = root.optJSONArray("reservoirs") ?: JSONArray()
            for (i in 0 until reservoirsJson.length()) {
                val obj = reservoirsJson.getJSONObject(i)
                val mappedTent = if (obj.isNull("tentId")) null else tentIdMap[obj.optLong("tentId")]
                val mappedRecipe = if (obj.isNull("activeRecipeId")) null else feedRecipeIdMap[obj.optLong("activeRecipeId")]
                dao.upsertReservoir(
                    ReservoirEntity(
                        tentId = mappedTent,
                        label = obj.getString("label"),
                        capacityLiters = obj.optDouble("capacityLiters", 47.0),
                        waterSource = runCatching { WaterSource.valueOf(obj.optString("waterSource", "RO")) }.getOrDefault(WaterSource.RO),
                        activeRecipeId = mappedRecipe,
                        filledAt = obj.optLong("filledAt", System.currentTimeMillis()),
                        initialPh = if (obj.isNull("initialPh")) null else obj.optDouble("initialPh"),
                        initialEc = if (obj.isNull("initialEc")) null else obj.optDouble("initialEc"),
                        lastCheckedPh = if (obj.isNull("lastCheckedPh")) null else obj.optDouble("lastCheckedPh"),
                        lastCheckedAt = if (obj.isNull("lastCheckedAt")) null else obj.optLong("lastCheckedAt"),
                        flushIntervalDays = obj.optInt("flushIntervalDays", 14),
                        lastFlushedAt = obj.optLong("lastFlushedAt", System.currentTimeMillis()),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            val phLogsJson = root.optJSONArray("phDosingLogs") ?: JSONArray()
            for (i in 0 until phLogsJson.length()) {
                val obj = phLogsJson.getJSONObject(i)
                dao.insertPhDosingLog(
                    PhDosingLogEntity(
                        waterSource = runCatching { WaterSource.valueOf(obj.optString("waterSource", "RO")) }.getOrDefault(WaterSource.RO),
                        direction = runCatching { PhDirection.valueOf(obj.optString("direction", "DOWN")) }.getOrDefault(PhDirection.DOWN),
                        stockLabel = obj.optString("stockLabel", "Working Stock"),
                        volumeLiters = obj.optDouble("volumeLiters", 10.0),
                        startPh = obj.optDouble("startPh", 7.0),
                        endPh = obj.optDouble("endPh", 6.0),
                        doseMl = obj.optDouble("doseMl", 1.0),
                        loggedAt = obj.optLong("loggedAt", System.currentTimeMillis())
                    )
                )
            }

            val condJson = root.optJSONArray("conditioningBatches") ?: JSONArray()
            for (i in 0 until condJson.length()) {
                val obj = condJson.getJSONObject(i)
                val mappedProfile = if (obj.isNull("profileId")) null else substrateProfileIdMap[obj.optLong("profileId")]
                dao.upsertConditioningBatch(
                    SubstrateConditioningBatchEntity(
                        profileId = mappedProfile,
                        label = obj.getString("label"),
                        startedAt = obj.optLong("startedAt", System.currentTimeMillis()),
                        targetReadyAt = obj.optLong("targetReadyAt", System.currentTimeMillis() + 14L * 86_400_000L),
                        amendmentNotes = obj.optString("amendmentNotes", ""),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            plantIdMap.size
        }
    }

    suspend fun exportLogsAsCsv(): String = withContext(Dispatchers.IO) {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val plantsById = dao.getAllPlantsOnce().associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("RecordType,PlantName,Strain,Phase,Timestamp,TempC,HumidityPct,VpdKpa,WaterL,InputPH,RunoffPH,InputEC,RunoffEC,Notes")

        val tentsById = dao.getAllTentsOnce().associateBy { it.id }
        dao.getAllEnvironmentLogsOnce().forEach { e ->
            val p = e.plantId?.let { plantsById[it] }
            val label = p?.name ?: e.tentId?.let { tentsById[it]?.name } ?: "Grow Room"
            sb.appendLine(
                listOf(
                    "Environment",
                    label,
                    p?.strainName.orEmpty(),
                    p?.currentPhase?.label.orEmpty(),
                    dateFmt.format(Date(e.loggedAt)),
                    String.format(Locale.US, "%.1f", e.tempCelsius),
                    String.format(Locale.US, "%.1f", e.humidityPct),
                    String.format(Locale.US, "%.2f", e.vpdKpa),
                    "", "", "", "", "",
                    escapeCsv(e.notes)
                ).joinToString(",")
            )
        }

        dao.getAllFeedingLogsOnce().forEach { f ->
            val p = plantsById[f.plantId]
            sb.appendLine(
                listOf(
                    if (f.isFlush) "Flush" else "Feeding",
                    p?.name.orEmpty(),
                    p?.strainName.orEmpty(),
                    p?.currentPhase?.label.orEmpty(),
                    dateFmt.format(Date(f.loggedAt)),
                    "", "", "",
                    String.format(Locale.US, "%.2f", f.waterVolumeLiters),
                    f.inputPh?.toString().orEmpty(),
                    f.runoffPh?.toString().orEmpty(),
                    f.inputEc?.toString().orEmpty(),
                    f.runoffEc?.toString().orEmpty(),
                    escapeCsv("${f.nutrientBrand} ${f.additivesSummary} ${f.notes}".trim())
                ).joinToString(",")
            )
        }

        dao.getAllCareHealthLogsOnce().forEach { c ->
            val p = plantsById[c.plantId]
            val type = when {
                c.isHealthIssue -> c.healthIssueType.label
                c.customActionLabel.isNotBlank() -> c.customActionLabel
                else -> c.trainingType?.label ?: "Care"
            }
            sb.appendLine(
                listOf(
                    type,
                    p?.name.orEmpty(),
                    p?.strainName.orEmpty(),
                    p?.currentPhase?.label.orEmpty(),
                    dateFmt.format(Date(c.loggedAt)),
                    "", "", "", "", "", "", "", "",
                    escapeCsv(c.treatmentNotes)
                ).joinToString(",")
            )
        }

        sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val cleaned = raw.replace("\n", " ").replace("\"", "\"\"")
        return "\"$cleaned\""
    }
}
