package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.ExpenseCategory
import com.example.data.model.GrowthPhase
import com.example.data.model.HealthIssueType
import com.example.data.model.PhDirection
import com.example.data.model.PhotoperiodType
import com.example.data.model.PlantGenetics
import com.example.data.model.PlantOrigin
import com.example.data.model.RecipeUnitMode
import com.example.data.model.ReminderType
import com.example.data.model.SubstrateMediumType
import com.example.data.model.SubstrateType
import com.example.data.model.TrainingAndCareType
import com.example.data.model.WaterSource

class GrowConverters {
    @TypeConverter fun fromGenetics(v: PlantGenetics): String = v.name
    @TypeConverter fun toGenetics(v: String): PlantGenetics = PlantGenetics.valueOf(v)

    @TypeConverter fun fromPhotoperiod(v: PhotoperiodType): String = v.name
    @TypeConverter fun toPhotoperiod(v: String): PhotoperiodType = PhotoperiodType.valueOf(v)

    @TypeConverter fun fromOrigin(v: PlantOrigin): String = v.name
    @TypeConverter fun toOrigin(v: String): PlantOrigin = PlantOrigin.valueOf(v)

    @TypeConverter fun fromSubstrate(v: SubstrateType): String = v.name
    @TypeConverter fun toSubstrate(v: String): SubstrateType = SubstrateType.valueOf(v)

    @TypeConverter fun fromPhase(v: GrowthPhase): String = v.name
    @TypeConverter fun toPhase(v: String): GrowthPhase = GrowthPhase.valueOf(v)

    @TypeConverter fun fromTraining(v: TrainingAndCareType?): String? = v?.name
    @TypeConverter fun toTraining(v: String?): TrainingAndCareType? = v?.let { TrainingAndCareType.valueOf(it) }

    @TypeConverter fun fromHealthIssue(v: HealthIssueType): String = v.name
    @TypeConverter fun toHealthIssue(v: String): HealthIssueType = HealthIssueType.valueOf(v)

    @TypeConverter fun fromReminderType(v: ReminderType): String = v.name
    @TypeConverter fun toReminderType(v: String): ReminderType = ReminderType.valueOf(v)

    @TypeConverter fun fromExpenseCategory(v: ExpenseCategory): String = v.name
    @TypeConverter fun toExpenseCategory(v: String): ExpenseCategory = ExpenseCategory.valueOf(v)

    @TypeConverter fun fromWaterSource(v: WaterSource): String = v.name
    @TypeConverter fun toWaterSource(v: String): WaterSource = WaterSource.valueOf(v)

    @TypeConverter fun fromPhDirection(v: PhDirection): String = v.name
    @TypeConverter fun toPhDirection(v: String): PhDirection = PhDirection.valueOf(v)

    @TypeConverter fun fromRecipeUnitMode(v: RecipeUnitMode): String = v.name
    @TypeConverter fun toRecipeUnitMode(v: String): RecipeUnitMode = RecipeUnitMode.valueOf(v)

    @TypeConverter fun fromSubstrateMediumType(v: SubstrateMediumType): String = v.name
    @TypeConverter fun toSubstrateMediumType(v: String): SubstrateMediumType = SubstrateMediumType.valueOf(v)
}
