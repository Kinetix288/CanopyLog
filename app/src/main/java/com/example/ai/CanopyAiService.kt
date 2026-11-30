package com.example.ai

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import com.example.data.model.HealthIssueType
import com.example.data.model.PhotoperiodType
import com.example.data.model.PlantGenetics
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG = "CanopyAiService"

data class StrainLookupResult(
    val strainName: String,
    val breederSuggestion: String,
    val genetics: PlantGenetics,
    val photoperiodType: PhotoperiodType,
    val floweringWeeks: Int?,
    val summaryNotes: String,
    val searchQueries: List<String> = emptyList(),
    val sources: List<String> = emptyList()
)

data class DiagnosticLookupResult(
    val summary: String,
    val likelyCause: String,
    val recommendedAction: String,
    val sources: List<String> = emptyList()
)

data class LeafDiagnosisResult(
    val likelyIssue: String,
    val mappedIssueType: HealthIssueType,
    val severity: String, // "Low", "Medium", "High"
    val confidenceNote: String,
    val environmentCheck: String,
    val recommendedSteps: List<String>,
    val summary: String
)

data class TrichomeAnalysisResult(
    val clearRangePct: String,
    val milkyRangePct: String,
    val amberRangePct: String,
    val maturityStage: String,
    val harvestWindow: String,
    val visualCues: String,
    val summary: String
)

data class ParsedVoiceLog(
    val category: String, // "water", "feed", "env", "training", "note"
    val waterVolumeLiters: Double? = null,
    val inputPh: Double? = null,
    val inputEc: Double? = null,
    val tempCelsius: Double? = null,
    val humidityPct: Double? = null,
    val trainingAction: String? = null,
    val notes: String = ""
)

sealed interface AiLookupState<out T> {
    data object Idle : AiLookupState<Nothing>
    data object Loading : AiLookupState<Nothing>
    data class Success<T>(val data: T) : AiLookupState<T>
    data class Error(val message: String) : AiLookupState<Nothing>
}

sealed interface LiveVoiceState {
    data object Idle : LiveVoiceState
    data object Connecting : LiveVoiceState
    data object ConnectedListening : LiveVoiceState
    data object RecordingForParse : LiveVoiceState
    data object Parsing : LiveVoiceState
    data class Error(val message: String) : LiveVoiceState
}

class CanopyAiService {

    // Primary: Google Search-grounded Gemini 3.8 Flash model for up-to-date cultivar & horticulture info
    private val searchGroundedModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            tools = listOf(Tool.googleSearch())
        )
    }

    // Resilient Fallback: Strict JSON Schema Gemini 3.8 Flash model if Search Grounding tool is unavailable
    private val structuredStrainModel by lazy {
        val strainSchema = Schema.obj(
            properties = mapOf(
                "breeder" to Schema.string(description = "Primary known breeder name, or empty string if unknown"),
                "genetics" to Schema.enumeration(
                    values = listOf("Indica", "Sativa", "Hybrid"),
                    description = "Dominant plant genetics classification"
                ),
                "photoperiodType" to Schema.enumeration(
                    values = listOf("Photoperiod", "Autoflower"),
                    description = "Flowering trigger type"
                ),
                "floweringWeeks" to Schema.integer(
                    description = "Typical indoor flowering duration in whole weeks (e.g. 8 or 9)",
                    nullable = true
                ),
                "notes" to Schema.string(
                    description = "2 concise sentences on canopy stretch, preferred pH/VPD, and aroma profile"
                )
            ),
            optionalProperties = listOf("floweringWeeks")
        )
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = strainSchema
            }
        )
    }

    private val structuredDiagnosticModel by lazy {
        val diagSchema = Schema.obj(
            properties = mapOf(
                "likelyCause" to Schema.string(description = "Short most likely botanical cause"),
                "recommendedAction" to Schema.string(description = "Practical corrective horticulture action"),
                "summary" to Schema.string(description = "1-2 sentence overview")
            )
        )
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = diagSchema
            }
        )
    }

    // Multimodal Leaf Photo Doctor model (structured JSON output from leaf image + context)
    private val leafDoctorModel by lazy {
        val leafSchema = Schema.obj(
            properties = mapOf(
                "likelyIssue" to Schema.string(description = "Short specific diagnosis, e.g. 'Magnesium Deficiency', 'Spider Mites', 'Light Burn', or 'Healthy Foliage'"),
                "issueCategory" to Schema.enumeration(
                    values = listOf(
                        "NONE",
                        "PEST_SIGHTING",
                        "NUTRIENT_DEFICIENCY",
                        "NUTRIENT_TOXICITY",
                        "ROOT_STRESS",
                        "LIGHT_BURN",
                        "MOLD_HUMIDITY"
                    ),
                    description = "Closest matching diagnostic category"
                ),
                "severity" to Schema.enumeration(
                    values = listOf("Low", "Medium", "High"),
                    description = "Estimated severity level"
                ),
                "confidenceNote" to Schema.string(description = "Brief note on visible leaf cues observed in the photo"),
                "environmentCheck" to Schema.string(description = "Recommended pH, EC, VPD, or light distance check"),
                "recommendedSteps" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 4 concise, practical corrective steps for the grower"
                ),
                "summary" to Schema.string(description = "1-2 sentence plain-language summary")
            )
        )
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = leafSchema
            }
        )
    }

    // Multimodal Trichome / Harvest Window model
    private val trichomeDoctorModel by lazy {
        val trichomeSchema = Schema.obj(
            properties = mapOf(
                "clearRangePct" to Schema.string(description = "Estimated clear trichome % range, e.g. '10-15%'"),
                "milkyRangePct" to Schema.string(description = "Estimated cloudy/milky trichome % range, e.g. '70-80%'"),
                "amberRangePct" to Schema.string(description = "Estimated amber trichome % range, e.g. '10-15%'"),
                "maturityStage" to Schema.string(description = "Short maturity stage label, e.g. 'Early — Mostly Clear', 'Peak Milky Window', 'Balanced Milky/Amber', or 'Late — Heavy Amber'"),
                "harvestWindow" to Schema.string(description = "Suggested harvest timing window, e.g. 'Harvest in 3–7 days for balanced effect'"),
                "visualCues" to Schema.string(description = "Brief note on calyx resin heads, pistil browning, or photo focus caveats"),
                "summary" to Schema.string(description = "1-2 sentence practical harvest readiness summary")
            )
        )
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = trichomeSchema
            }
        )
    }

    // Structured JSON model for parsing spoken audio or text into Quick Log fields
    private val voiceLogParserModel by lazy {
        val logSchema = Schema.obj(
            properties = mapOf(
                "category" to Schema.enumeration(
                    values = listOf("water", "feed", "env", "training", "note"),
                    description = "Best matching log category"
                ),
                "waterVolumeLiters" to Schema.double(
                    description = "Water volume converted to Liters if mentioned (1 gal = 3.785 L)",
                    nullable = true
                ),
                "inputPh" to Schema.double(
                    description = "Input water/nutrient pH if mentioned",
                    nullable = true
                ),
                "inputEc" to Schema.double(
                    description = "Input EC in mS/cm if mentioned (convert PPM 500 by dividing by 500)",
                    nullable = true
                ),
                "tempCelsius" to Schema.double(
                    description = "Temperature converted to Celsius if mentioned",
                    nullable = true
                ),
                "humidityPct" to Schema.double(
                    description = "Relative humidity percentage if mentioned",
                    nullable = true
                ),
                "trainingAction" to Schema.string(
                    description = "Training or care technique if mentioned (e.g., Topping, LST, Defoliation)",
                    nullable = true
                ),
                "notes" to Schema.string(
                    description = "Clean, concise summary note capturing all spoken details"
                )
            ),
            optionalProperties = listOf(
                "waterVolumeLiters", "inputPh", "inputEc", "tempCelsius", "humidityPct", "trainingAction"
            )
        )
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = logSchema
            }
        )
    }

    // Gemini Live API model for real-time grow room voice conversations
    @OptIn(PublicPreviewAPI::class)
    private val liveModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = "gemini-3.8-live",
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
            },
            systemInstruction = content {
                text(
                    "You are CanopyLog's concise, hands-free indoor gardening voice assistant. " +
                        "Help the grower log watering, pH, EC, VPD, training, or diagnose plant symptoms in 1-2 short, practical sentences."
                )
            }
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private var activeLiveSession: LiveSession? = null

    suspend fun lookupStrainWithSearch(queryStrain: String): StrainLookupResult {
        val cleanStrain = queryStrain.trim()
        val searchPrompt = """
            Use Google Search to look up indoor horticultural cultivar specifications for the plant strain "$cleanStrain" for a legal grow journal.
            Reply with ONLY these 5 plain-text labeled lines (no markdown asterisks, no bullets):
            BREEDER: <primary known breeder or Unknown>
            GENETICS: <Indica, Sativa, or Hybrid>
            TYPE: <Autoflower or Photoperiod>
            FLOWERING_WEEKS: <single whole number of weeks, e.g. 9>
            NOTES: <2 concise sentences on stretch, preferred VPD/pH, and terpene/aroma notes>
        """.trimIndent()

        // Try Google Search Grounding first; if the tool call fails or times out, fall back to structured JSON Gemini 3.8 Flash
        return try {
            val response = withTimeout(20_000L) {
                searchGroundedModel.generateContent(searchPrompt)
            }
            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) throw IllegalStateException("Search lookup returned empty response.")

            val lines = parseLabeledLines(text)
            val genetics = parseGenetics(lines["GENETICS"].orEmpty())
            val photoperiod = parsePhotoperiod(lines["TYPE"].orEmpty(), cleanStrain)
            val weeks = extractFirstInteger(lines["FLOWERING_WEEKS"].orEmpty())?.coerceIn(5, 16)
            val breeder = sanitizeValue(lines["BREEDER"].orEmpty())
                .takeIf { it.isNotBlank() && !it.equals("Unknown", true) && !it.equals("N/A", true) }
                .orEmpty()
            val notes = sanitizeValue(lines["NOTES"].orEmpty()).ifBlank { sanitizeValue(text).take(260) }

            val meta = response.candidates.firstOrNull()?.groundingMetadata
            val queries = meta?.webSearchQueries.orEmpty()
            val sources = meta?.groundingChunks
                ?.mapNotNull { it.web?.title ?: it.web?.uri }
                ?.distinct()
                ?.take(3)
                .orEmpty()

            StrainLookupResult(
                strainName = cleanStrain,
                breederSuggestion = breeder,
                genetics = genetics,
                photoperiodType = photoperiod,
                floweringWeeks = weeks,
                summaryNotes = notes,
                searchQueries = queries,
                sources = sources
            )
        } catch (timeoutErr: TimeoutCancellationException) {
            Log.w(TAG, "Google Search strain lookup timed out, falling back to structured Gemini 3.8 Flash", timeoutErr)
            lookupStrainStructuredFallback(cleanStrain)
        } catch (e: CancellationException) {
            throw e
        } catch (searchErr: Exception) {
            Log.w(TAG, "Google Search strain lookup failed, falling back to structured Gemini 3.8 Flash", searchErr)
            lookupStrainStructuredFallback(cleanStrain)
        }
    }

    private suspend fun lookupStrainStructuredFallback(cleanStrain: String): StrainLookupResult {
        val prompt = """
            Provide indoor horticultural cultivar specifications for the plant strain "$cleanStrain" for an agricultural grow journal.
            Include primary breeder (if widely known), Indica/Sativa/Hybrid genetics, Photoperiod or Autoflower type, typical indoor flowering weeks, and 2 concise growing tip sentences (stretch, VPD/pH, aroma).
        """.trimIndent()

        val response = withTimeout(40_000L) {
            structuredStrainModel.generateContent(prompt)
        }
        val rawJson = response.text ?: throw IllegalStateException("Strain lookup returned an empty response.")
        val json = JSONObject(rawJson)

        val breeder = json.optString("breeder", "").trim()
            .takeIf { it.isNotBlank() && !it.equals("Unknown", true) }
            .orEmpty()
        val genetics = parseGenetics(json.optString("genetics", "Hybrid"))
        val photoperiod = parsePhotoperiod(json.optString("photoperiodType", "Photoperiod"), cleanStrain)
        val weeks = if (json.isNull("floweringWeeks")) null else json.optInt("floweringWeeks", 0).takeIf { it > 0 }?.coerceIn(5, 16)
        val notes = json.optString("notes", "").trim()

        return StrainLookupResult(
            strainName = cleanStrain,
            breederSuggestion = breeder,
            genetics = genetics,
            photoperiodType = photoperiod,
            floweringWeeks = weeks,
            summaryNotes = notes,
            searchQueries = emptyList(),
            sources = emptyList()
        )
    }

    suspend fun lookupDiagnosticWithSearch(
        symptoms: String,
        substrateLabel: String,
        phaseLabel: String
    ): DiagnosticLookupResult {
        val prompt = """
            Use Google Search to check indoor horticulture guidance for a plant in $phaseLabel growing in $substrateLabel showing: "$symptoms".
            Reply with ONLY these 3 plain-text labeled lines (no markdown asterisks or bullets):
            CAUSE: <short most likely cause>
            ACTION: <concise, practical corrective step including target pH/EC if applicable>
            SUMMARY: <1-2 sentence overview>
        """.trimIndent()

        return try {
            val response = withTimeout(20_000L) {
                searchGroundedModel.generateContent(prompt)
            }
            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) throw IllegalStateException("Diagnostic search returned an empty response.")

            val lines = parseLabeledLines(text)
            val meta = response.candidates.firstOrNull()?.groundingMetadata
            val sources = meta?.groundingChunks
                ?.mapNotNull { it.web?.title ?: it.web?.uri }
                ?.distinct()
                ?.take(3)
                .orEmpty()

            DiagnosticLookupResult(
                summary = sanitizeValue(lines["SUMMARY"].orEmpty()).ifBlank { sanitizeValue(text).take(260) },
                likelyCause = sanitizeValue(lines["CAUSE"].orEmpty()).ifBlank { "Check root-zone pH & VPD" },
                recommendedAction = sanitizeValue(lines["ACTION"].orEmpty()).ifBlank { sanitizeValue(text).take(220) },
                sources = sources
            )
        } catch (timeoutErr: TimeoutCancellationException) {
            Log.w(TAG, "Google Search diagnostic lookup timed out, falling back to structured Gemini 3.8 Flash", timeoutErr)
            lookupDiagnosticStructuredFallback(symptoms, substrateLabel, phaseLabel)
        } catch (e: CancellationException) {
            throw e
        } catch (searchErr: Exception) {
            Log.w(TAG, "Google Search diagnostic lookup failed, falling back to structured Gemini 3.8 Flash", searchErr)
            lookupDiagnosticStructuredFallback(symptoms, substrateLabel, phaseLabel)
        }
    }

    private suspend fun lookupDiagnosticStructuredFallback(
        symptoms: String,
        substrateLabel: String,
        phaseLabel: String
    ): DiagnosticLookupResult {
        val response = withTimeout(40_000L) {
            structuredDiagnosticModel.generateContent(
                "Diagnose indoor plant symptoms for a plant in $phaseLabel grown in $substrateLabel showing: \"$symptoms\". Provide likelyCause, recommendedAction (with pH/EC/VPD guidance), and a brief summary."
            )
        }
        val rawJson = response.text ?: throw IllegalStateException("Diagnostic lookup returned an empty response.")
        val json = JSONObject(rawJson)
        return DiagnosticLookupResult(
            summary = json.optString("summary", "").trim(),
            likelyCause = json.optString("likelyCause", "Check root-zone pH & VPD").trim(),
            recommendedAction = json.optString("recommendedAction", "").trim(),
            sources = emptyList()
        )
    }

    suspend fun analyzeLeafPhoto(
        jpegBytes: ByteArray,
        strainName: String?,
        phaseLabel: String?,
        substrateLabel: String?,
        telemetryContext: String = "",
        userSymptoms: String
    ): LeafDiagnosisResult {
        val contextDesc = buildList {
            if (!strainName.isNullOrBlank()) add("Cultivar: $strainName")
            if (!phaseLabel.isNullOrBlank()) add("Growth phase: $phaseLabel")
            if (!substrateLabel.isNullOrBlank()) add("Substrate: $substrateLabel")
            if (telemetryContext.isNotBlank()) add("Recent Telemetry: $telemetryContext")
            if (userSymptoms.isNotBlank()) add("Grower notes: $userSymptoms")
        }.joinToString(". ")

        val response = withTimeout(60_000L) {
            leafDoctorModel.generateContent(
                content {
                    inlineData(jpegBytes, "image/jpeg")
                    text(
                        "Examine this indoor plant foliage photo for a horticulture grow journal. " +
                            (if (contextDesc.isNotBlank()) "Context: $contextDesc. " else "") +
                            "Use the provided substrate target pH, recent feeding inflow/runoff pH & EC, and 7-day average VPD/Temp/RH to distinguish root-zone pH lockout or VPD stress from true nutrient deficiencies, toxicities, pests, mold, or light burn. " +
                            "Provide clear, practical corrective steps and specific root-zone/climate checks."
                    )
                }
            )
        }

        val rawJson = response.text ?: throw IllegalStateException("Leaf Doctor returned an empty response.")
        val json = JSONObject(rawJson)
        val mappedType = runCatching {
            HealthIssueType.valueOf(json.optString("issueCategory", "NONE"))
        }.getOrDefault(HealthIssueType.NUTRIENT_DEFICIENCY)

        val stepsArray = json.optJSONArray("recommendedSteps")
        val steps = buildList {
            if (stepsArray != null) {
                for (i in 0 until stepsArray.length()) {
                    val s = stepsArray.optString(i).trim()
                    if (s.isNotBlank()) add(s)
                }
            }
        }

        return LeafDiagnosisResult(
            likelyIssue = json.optString("likelyIssue", "Foliage Stress Check").trim(),
            mappedIssueType = mappedType,
            severity = json.optString("severity", "Medium").trim().ifBlank { "Medium" },
            confidenceNote = json.optString("confidenceNote", "").trim(),
            environmentCheck = json.optString("environmentCheck", "").trim(),
            recommendedSteps = steps,
            summary = json.optString("summary", "").trim()
        )
    }

    suspend fun analyzeTrichomePhoto(
        jpegBytes: ByteArray,
        strainName: String?,
        phaseLabel: String?,
        floweringDays: Int?,
        userNotes: String
    ): TrichomeAnalysisResult {
        val contextDesc = buildList {
            if (!strainName.isNullOrBlank()) add("Cultivar: $strainName")
            if (!phaseLabel.isNullOrBlank()) add("Current phase: $phaseLabel")
            if (floweringDays != null && floweringDays > 0) add("Days in current stage: $floweringDays")
            if (userNotes.isNotBlank()) add("Grower notes: $userNotes")
        }.joinToString(". ")

        val response = withTimeout(60_000L) {
            trichomeDoctorModel.generateContent(
                content {
                    inlineData(jpegBytes, "image/jpeg")
                    text(
                        "Inspect this close-up/macro floral bud photo for a legal indoor horticulture harvest journal. " +
                            (if (contextDesc.isNotBlank()) "Context: $contextDesc. " else "") +
                            "Focus on calyx trichome gland heads (ignoring sugar leaf tips which mature earlier). " +
                            "Estimate percentage ranges of Clear, Milky/Cloudy, and Amber trichomes, classify the maturity stage, and suggest a practical harvest window."
                    )
                }
            )
        }

        val rawJson = response.text ?: throw IllegalStateException("Trichome analyzer returned an empty response.")
        val json = JSONObject(rawJson)
        return TrichomeAnalysisResult(
            clearRangePct = json.optString("clearRangePct", "—").trim(),
            milkyRangePct = json.optString("milkyRangePct", "—").trim(),
            amberRangePct = json.optString("amberRangePct", "—").trim(),
            maturityStage = json.optString("maturityStage", "Check Under Loupe").trim(),
            harvestWindow = json.optString("harvestWindow", "Re-check in 3–5 days").trim(),
            visualCues = json.optString("visualCues", "").trim(),
            summary = json.optString("summary", "").trim()
        )
    }

    private fun parseLabeledLines(raw: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        raw.lines().forEach { line ->
            if (":" in line) {
                val rawKey = line.substringBefore(":")
                val cleanKey = rawKey.replace(Regex("[^A-Za-z_]"), "").trim().uppercase()
                val cleanVal = sanitizeValue(line.substringAfter(":", ""))
                if (cleanKey.isNotBlank() && cleanVal.isNotBlank()) {
                    result[cleanKey] = cleanVal
                }
            }
        }
        return result
    }

    private fun sanitizeValue(value: String): String =
        value.replace("**", "").replace("__", "").trim().trimStart('-', '•', '*').trim()

    private fun extractFirstInteger(raw: String): Int? =
        Regex("\\d+").find(raw)?.value?.toIntOrNull()

    private fun parseGenetics(raw: String): PlantGenetics {
        val lower = raw.lowercase()
        return when {
            "hybrid" in lower -> PlantGenetics.HYBRID
            "indica" in lower && "sativa" !in lower -> PlantGenetics.INDICA
            "sativa" in lower && "indica" !in lower -> PlantGenetics.SATIVA
            else -> PlantGenetics.HYBRID
        }
    }

    private fun parsePhotoperiod(raw: String, strainQuery: String): PhotoperiodType {
        val lower = raw.lowercase()
        return if ("auto" in lower || "auto" in strainQuery.lowercase()) {
            PhotoperiodType.AUTOFLOWER
        } else {
            PhotoperiodType.PHOTOPERIOD
        }
    }

    suspend fun parseAudioLog(wavBytes: ByteArray): ParsedVoiceLog {
        val response = withTimeout(60_000L) {
            voiceLogParserModel.generateContent(
                content {
                    inlineData(wavBytes, "audio/wav")
                    text(
                        "Listen to this short grow-room voice log and extract structured fields. " +
                            "Convert gallons to Liters and Fahrenheit to Celsius if spoken in imperial."
                    )
                }
            )
        }
        return parseJsonToVoiceLog(response.text)
    }

    suspend fun parseTextLog(spokenOrTypedNote: String): ParsedVoiceLog {
        val response = withTimeout(60_000L) {
            voiceLogParserModel.generateContent(
                "Parse this grow-room update into structured JSON fields (convert gal->L and F->C if needed): \"$spokenOrTypedNote\""
            )
        }
        return parseJsonToVoiceLog(response.text)
    }

    private fun parseJsonToVoiceLog(rawJson: String?): ParsedVoiceLog {
        val text = rawJson ?: throw IllegalStateException("Voice parser returned an empty response.")
        val json = JSONObject(text)
        return ParsedVoiceLog(
            category = json.optString("category", "note"),
            waterVolumeLiters = if (json.isNull("waterVolumeLiters")) null else json.optDouble("waterVolumeLiters").takeIf { !it.isNaN() },
            inputPh = if (json.isNull("inputPh")) null else json.optDouble("inputPh").takeIf { !it.isNaN() },
            inputEc = if (json.isNull("inputEc")) null else json.optDouble("inputEc").takeIf { !it.isNaN() },
            tempCelsius = if (json.isNull("tempCelsius")) null else json.optDouble("tempCelsius").takeIf { !it.isNaN() },
            humidityPct = if (json.isNull("humidityPct")) null else json.optDouble("humidityPct").takeIf { !it.isNaN() },
            trainingAction = if (json.isNull("trainingAction")) null else json.optString("trainingAction").takeIf { it.isNotBlank() },
            notes = json.optString("notes", "")
        )
    }

    @SuppressLint("MissingPermission")
    @OptIn(PublicPreviewAPI::class)
    suspend fun startLiveVoiceConversation() {
        stopLiveVoiceConversation()
        val session = withTimeout(30_000L) {
            liveModel.connect()
        }
        activeLiveSession = session
        session.startAudioConversation()
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun stopLiveVoiceConversation() {
        val session = activeLiveSession
        activeLiveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            runCatching { session.close() }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun recordShortWavClip(isRecording: () -> Boolean): ByteArray = withContext(Dispatchers.IO) {
        val sampleRate = 16000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding).coerceAtLeast(2048)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            encoding,
            minBuf * 2
        )
        val pcmOut = ByteArrayOutputStream()
        val buffer = ByteArray(minBuf)
        val maxBytes = sampleRate * 2 * 15 // 15 seconds cap

        try {
            recorder.startRecording()
            while (isRecording() && pcmOut.size() < maxBytes) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    pcmOut.write(buffer, 0, read)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Audio capture error", e)
            throw e
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }

        val pcmBytes = pcmOut.toByteArray()
        wrapPcmAsWav(pcmBytes, sampleRate, 1, 16)
    }

    private fun wrapPcmAsWav(pcm: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val dataSize = pcm.size
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(dataSize)
        }.array()
        return header + pcm
    }
}
