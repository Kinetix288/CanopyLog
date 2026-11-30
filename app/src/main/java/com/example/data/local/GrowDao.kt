package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CareHealthLogEntity
import com.example.data.model.CuringBatchEntity
import com.example.data.model.EnvironmentLogEntity
import com.example.data.model.FeedRecipeEntity
import com.example.data.model.FeedRecipeStepEntity
import com.example.data.model.FeedingLogEntity
import com.example.data.model.GrowExpenseEntity
import com.example.data.model.GrowReminderEntity
import com.example.data.model.GrowTentEntity
import com.example.data.model.GrowthPhase
import com.example.data.model.HarvestRecordEntity
import com.example.data.model.NutrientRecipeEntity
import com.example.data.model.PhDosingLogEntity
import com.example.data.model.PhaseTargetOverrideEntity
import com.example.data.model.PhaseTransitionEntity
import com.example.data.model.PlantEntity
import com.example.data.model.PlantPhotoEntity
import com.example.data.model.ReservoirEntity
import com.example.data.model.SubstrateConditioningBatchEntity
import com.example.data.model.SubstrateProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GrowDao {

    // Tents
    @Query("SELECT * FROM grow_tents ORDER BY createdAt ASC")
    fun observeTents(): Flow<List<GrowTentEntity>>

    @Query("SELECT * FROM grow_tents ORDER BY createdAt ASC")
    suspend fun getAllTentsOnce(): List<GrowTentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTent(tent: GrowTentEntity): Long

    @Update
    suspend fun updateTent(tent: GrowTentEntity)

    @Query("DELETE FROM grow_tents WHERE id = :id")
    suspend fun deleteTent(id: Long)

    // Plants
    @Query("SELECT * FROM plants ORDER BY isArchived ASC, plantedAt DESC")
    fun observePlants(): Flow<List<PlantEntity>>

    @Query("SELECT * FROM plants WHERE id = :plantId")
    fun observePlant(plantId: Long): Flow<PlantEntity?>

    @Query("SELECT * FROM plants")
    suspend fun getAllPlantsOnce(): List<PlantEntity>

    @Query("SELECT * FROM plants WHERE id = :plantId")
    suspend fun getPlantOnce(plantId: Long): PlantEntity?

    @Query("SELECT * FROM plants WHERE tentId = :tentId AND isArchived = 0")
    suspend fun getActivePlantsInTent(tentId: Long): List<PlantEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlant(plant: PlantEntity): Long

    @Update
    suspend fun updatePlant(plant: PlantEntity)

    @Query("DELETE FROM plants WHERE id = :plantId")
    suspend fun deletePlant(plantId: Long)

    // Phase transitions
    @Query("SELECT * FROM phase_transitions WHERE plantId = :plantId ORDER BY transitionedAt ASC")
    fun observePhaseTransitions(plantId: Long): Flow<List<PhaseTransitionEntity>>

    @Query("SELECT * FROM phase_transitions ORDER BY transitionedAt ASC")
    suspend fun getAllTransitionsOnce(): List<PhaseTransitionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhaseTransition(transition: PhaseTransitionEntity): Long

    // Feeding logs
    @Query("SELECT * FROM feeding_logs ORDER BY loggedAt DESC")
    fun observeAllFeedingLogs(): Flow<List<FeedingLogEntity>>

    @Query("SELECT * FROM feeding_logs WHERE plantId = :plantId ORDER BY loggedAt DESC")
    fun observeFeedingLogs(plantId: Long): Flow<List<FeedingLogEntity>>

    @Query("SELECT * FROM feeding_logs ORDER BY loggedAt ASC")
    suspend fun getAllFeedingLogsOnce(): List<FeedingLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedingLog(log: FeedingLogEntity): Long

    @Query("DELETE FROM feeding_logs WHERE id = :id")
    suspend fun deleteFeedingLog(id: Long)

    // Environment logs
    @Query("SELECT * FROM environment_logs ORDER BY loggedAt DESC")
    fun observeAllEnvironmentLogs(): Flow<List<EnvironmentLogEntity>>

    @Query("SELECT * FROM environment_logs WHERE plantId = :plantId ORDER BY loggedAt DESC")
    fun observeEnvironmentLogs(plantId: Long): Flow<List<EnvironmentLogEntity>>

    @Query("SELECT * FROM environment_logs ORDER BY loggedAt ASC")
    suspend fun getAllEnvironmentLogsOnce(): List<EnvironmentLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnvironmentLog(log: EnvironmentLogEntity): Long

    @Query("DELETE FROM environment_logs WHERE id = :id")
    suspend fun deleteEnvironmentLog(id: Long)

    // Care & Health logs
    @Query("SELECT * FROM care_health_logs ORDER BY loggedAt DESC")
    fun observeAllCareHealthLogs(): Flow<List<CareHealthLogEntity>>

    @Query("SELECT * FROM care_health_logs WHERE plantId = :plantId ORDER BY loggedAt DESC")
    fun observeCareHealthLogs(plantId: Long): Flow<List<CareHealthLogEntity>>

    @Query("SELECT * FROM care_health_logs ORDER BY loggedAt ASC")
    suspend fun getAllCareHealthLogsOnce(): List<CareHealthLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCareHealthLog(log: CareHealthLogEntity): Long

    @Query("DELETE FROM care_health_logs WHERE id = :id")
    suspend fun deleteCareHealthLog(id: Long)

    // Photos
    @Query("SELECT * FROM plant_photos ORDER BY capturedAt DESC")
    fun observeAllPhotos(): Flow<List<PlantPhotoEntity>>

    @Query("SELECT * FROM plant_photos WHERE plantId = :plantId ORDER BY capturedAt DESC")
    fun observePhotos(plantId: Long): Flow<List<PlantPhotoEntity>>

    @Query("SELECT * FROM plant_photos ORDER BY capturedAt DESC")
    suspend fun getAllPhotosOnce(): List<PlantPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PlantPhotoEntity): Long

    @Query("DELETE FROM plant_photos WHERE id = :id")
    suspend fun deletePhoto(id: Long)

    // Harvest
    @Query("SELECT * FROM harvest_records ORDER BY harvestedAt DESC")
    fun observeAllHarvestRecords(): Flow<List<HarvestRecordEntity>>

    @Query("SELECT * FROM harvest_records WHERE plantId = :plantId LIMIT 1")
    fun observeHarvestRecord(plantId: Long): Flow<HarvestRecordEntity?>

    @Query("SELECT * FROM harvest_records")
    suspend fun getAllHarvestRecordsOnce(): List<HarvestRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHarvestRecord(record: HarvestRecordEntity): Long

    // Reminders
    @Query("SELECT * FROM grow_reminders ORDER BY isCompleted ASC, dueAt ASC")
    fun observeReminders(): Flow<List<GrowReminderEntity>>

    @Query("SELECT * FROM grow_reminders WHERE isCompleted = 0 AND dueAt <= :cutoffMillis ORDER BY dueAt ASC")
    suspend fun getDueIncompleteReminders(cutoffMillis: Long): List<GrowReminderEntity>

    @Query("SELECT * FROM grow_reminders ORDER BY dueAt ASC")
    suspend fun getAllRemindersOnce(): List<GrowReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: GrowReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: GrowReminderEntity)

    @Query("DELETE FROM grow_reminders WHERE id = :id")
    suspend fun deleteReminder(id: Long)

    // Nutrient Recipes
    @Query("SELECT * FROM nutrient_recipes ORDER BY createdAt DESC")
    fun observeRecipes(): Flow<List<NutrientRecipeEntity>>

    @Query("SELECT * FROM nutrient_recipes ORDER BY createdAt DESC")
    suspend fun getAllRecipesOnce(): List<NutrientRecipeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipe(recipe: NutrientRecipeEntity): Long

    @Query("DELETE FROM nutrient_recipes WHERE id = :id")
    suspend fun deleteRecipe(id: Long)

    // Phase Target Overrides
    @Query("SELECT * FROM phase_target_overrides")
    fun observePhaseTargetOverrides(): Flow<List<PhaseTargetOverrideEntity>>

    @Query("SELECT * FROM phase_target_overrides")
    suspend fun getAllPhaseTargetOverridesOnce(): List<PhaseTargetOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhaseTargetOverride(override: PhaseTargetOverrideEntity)

    @Query("DELETE FROM phase_target_overrides WHERE phase = :phase")
    suspend fun deletePhaseTargetOverride(phase: GrowthPhase)

    // Curing & Drying Batches
    @Query("SELECT * FROM curing_batches ORDER BY isCompleted ASC, lastBurpedAt ASC")
    fun observeCuringBatches(): Flow<List<CuringBatchEntity>>

    @Query("SELECT * FROM curing_batches ORDER BY startedAt DESC")
    suspend fun getAllCuringBatchesOnce(): List<CuringBatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCuringBatch(batch: CuringBatchEntity): Long

    @Query("DELETE FROM curing_batches WHERE id = :id")
    suspend fun deleteCuringBatch(id: Long)

    // Grow Expenses
    @Query("SELECT * FROM grow_expenses ORDER BY incurredAt DESC")
    fun observeExpenses(): Flow<List<GrowExpenseEntity>>

    @Query("SELECT * FROM grow_expenses ORDER BY incurredAt DESC")
    suspend fun getAllExpensesOnce(): List<GrowExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: GrowExpenseEntity): Long

    @Query("DELETE FROM grow_expenses WHERE id = :id")
    suspend fun deleteExpense(id: Long)

    // Feed Recipes & Ordered Steps
    @Query("SELECT * FROM feed_recipes ORDER BY createdAt DESC")
    fun observeFeedRecipes(): Flow<List<FeedRecipeEntity>>

    @Query("SELECT * FROM feed_recipes ORDER BY createdAt DESC")
    suspend fun getAllFeedRecipesOnce(): List<FeedRecipeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeedRecipe(recipe: FeedRecipeEntity): Long

    @Query("DELETE FROM feed_recipes WHERE id = :id")
    suspend fun deleteFeedRecipe(id: Long)

    @Query("SELECT * FROM feed_recipe_steps ORDER BY sortOrder ASC, id ASC")
    fun observeAllFeedRecipeSteps(): Flow<List<FeedRecipeStepEntity>>

    @Query("SELECT * FROM feed_recipe_steps ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllFeedRecipeStepsOnce(): List<FeedRecipeStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedRecipeStep(step: FeedRecipeStepEntity): Long

    @Query("DELETE FROM feed_recipe_steps WHERE recipeId = :recipeId")
    suspend fun deleteFeedRecipeStepsForRecipe(recipeId: Long)

    // Active Reservoirs
    @Query("SELECT * FROM reservoirs ORDER BY filledAt DESC")
    fun observeReservoirs(): Flow<List<ReservoirEntity>>

    @Query("SELECT * FROM reservoirs ORDER BY filledAt DESC")
    suspend fun getAllReservoirsOnce(): List<ReservoirEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReservoir(reservoir: ReservoirEntity): Long

    @Query("DELETE FROM reservoirs WHERE id = :id")
    suspend fun deleteReservoir(id: Long)

    // pH Dosing Logs
    @Query("SELECT * FROM ph_dosing_logs ORDER BY loggedAt DESC")
    fun observePhDosingLogs(): Flow<List<PhDosingLogEntity>>

    @Query("SELECT * FROM ph_dosing_logs ORDER BY loggedAt DESC")
    suspend fun getAllPhDosingLogsOnce(): List<PhDosingLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhDosingLog(log: PhDosingLogEntity): Long

    @Query("DELETE FROM ph_dosing_logs WHERE id = :id")
    suspend fun deletePhDosingLog(id: Long)

    // Substrate Profiles & Conditioning Batches
    @Query("SELECT * FROM substrate_profiles ORDER BY createdAt DESC")
    fun observeSubstrateProfiles(): Flow<List<SubstrateProfileEntity>>

    @Query("SELECT * FROM substrate_profiles ORDER BY createdAt DESC")
    suspend fun getAllSubstrateProfilesOnce(): List<SubstrateProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubstrateProfile(profile: SubstrateProfileEntity): Long

    @Query("DELETE FROM substrate_profiles WHERE id = :id")
    suspend fun deleteSubstrateProfile(id: Long)

    @Query("SELECT * FROM substrate_conditioning_batches ORDER BY isCompleted ASC, targetReadyAt ASC")
    fun observeConditioningBatches(): Flow<List<SubstrateConditioningBatchEntity>>

    @Query("SELECT * FROM substrate_conditioning_batches ORDER BY startedAt DESC")
    suspend fun getAllConditioningBatchesOnce(): List<SubstrateConditioningBatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConditioningBatch(batch: SubstrateConditioningBatchEntity): Long

    @Query("DELETE FROM substrate_conditioning_batches WHERE id = :id")
    suspend fun deleteConditioningBatch(id: Long)

    // Clear all for restore / factory reset
    @Query("DELETE FROM substrate_conditioning_batches")
    suspend fun clearConditioningBatches()

    @Query("DELETE FROM substrate_profiles")
    suspend fun clearSubstrateProfiles()

    @Query("DELETE FROM ph_dosing_logs")
    suspend fun clearPhDosingLogs()

    @Query("DELETE FROM reservoirs")
    suspend fun clearReservoirs()

    @Query("DELETE FROM feed_recipe_steps")
    suspend fun clearFeedRecipeSteps()

    @Query("DELETE FROM feed_recipes")
    suspend fun clearFeedRecipes()

    @Query("DELETE FROM grow_expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM curing_batches")
    suspend fun clearCuringBatches()

    @Query("DELETE FROM grow_reminders")
    suspend fun clearReminders()

    @Query("DELETE FROM harvest_records")
    suspend fun clearHarvestRecords()

    @Query("DELETE FROM plant_photos")
    suspend fun clearPhotos()

    @Query("DELETE FROM care_health_logs")
    suspend fun clearCareHealthLogs()

    @Query("DELETE FROM environment_logs")
    suspend fun clearEnvironmentLogs()

    @Query("DELETE FROM feeding_logs")
    suspend fun clearFeedingLogs()

    @Query("DELETE FROM phase_transitions")
    suspend fun clearTransitions()

    @Query("DELETE FROM plants")
    suspend fun clearPlants()

    @Query("DELETE FROM grow_tents")
    suspend fun clearTents()

    @Query("DELETE FROM nutrient_recipes")
    suspend fun clearRecipes()

    @Query("DELETE FROM phase_target_overrides")
    suspend fun clearPhaseTargetOverrides()
}
