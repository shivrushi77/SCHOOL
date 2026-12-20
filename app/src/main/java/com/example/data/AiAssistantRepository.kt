package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.core.MarathiDateUtils
import com.example.model.CustomReportColumn
import com.example.model.CustomReportTemplate
import com.example.model.PoshanRecipe
import com.example.model.StudentRecord
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiAssistantRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiPoshanParsed(
    val beneficiaries: Int,
    val pat: Int,
    val dayType: String,
    val recipeId: String
)

class AiAssistantRepository {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // --- 1. Marathi Application & Letter Streaming Generator ---
    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    fun generateMarathiApplicationStream(
        userPrompt: String,
        category: String,
        schoolContext: String
    ): Flow<String> = flow {
        val fullPrompt = """
            तुम्ही महाराष्ट्र राज्यातील जिल्हा परिषद मराठी प्राथमिक शाळेचे अनुभवी मुख्याध्यापक व लिपिक सहाय्यक आहात.
            खालील संदर्भाचा वापर करून अचूक, औपचारिक, शुद्ध मराठीत '$category' तयार करा.
            शाळा व संदर्भ माहिती:
            $schoolContext

            वापरकर्त्याची सूचना / बोललेला मजकूर:
            $userPrompt

            अर्ज किंवा पत्रात प्रति, दिनांक, विषय, महोदय, मुख्य मजकूर व आपला विश्वासू / स्वाक्षरी रकाना स्पष्टपणे लिहा.
        """.trimIndent()

        val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
            sb.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("AI कडून रिक्त उत्तर प्राप्त झाले.")
        }
    }

    // --- 2. Structured Student Extraction from Voice/Text ---
    private val studentSchema = Schema.obj(
        properties = mapOf(
            "regNo" to Schema.string("General register number"),
            "prefix" to Schema.string("कु. or श्री."),
            "studentName" to Schema.string("Full student name in Marathi"),
            "fatherName" to Schema.string("Father name in Marathi"),
            "motherName" to Schema.string("Mother name in Marathi"),
            "parentMobile" to Schema.string("10 digit mobile number"),
            "penId" to Schema.string("11 digit PEN ID"),
            "aadhaar" to Schema.string("12 digit Aadhaar number"),
            "religion" to Schema.string("Religion in Marathi e.g. हिंदू"),
            "caste" to Schema.string("Caste in Marathi e.g. कुणबी"),
            "subCaste" to Schema.string("Sub-caste in Marathi"),
            "birthPlace" to Schema.string("Birth place village/town in Marathi"),
            "dobFormatted" to Schema.string("DD/MM/YYYY"),
            "prevSchool" to Schema.string("Previous school in Marathi"),
            "admDate" to Schema.string("DD/MM/YYYY"),
            "admClass" to Schema.string("e.g. १ ली"),
            "currentClass" to Schema.string("e.g. ४ थी")
        ),
        optionalProperties = listOf(
            "regNo", "prefix", "fatherName", "motherName", "parentMobile", "penId",
            "aadhaar", "religion", "caste", "subCaste", "birthPlace", "dobFormatted",
            "prevSchool", "admDate", "admClass", "currentClass"
        )
    )

    private fun studentJsonConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studentSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryStudentModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = studentJsonConfig(ThinkingLevel.LOW))
    }

    private val fallbackStudentModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = studentJsonConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun parseVoiceOrTextToStudent(spokenText: String): Result<StudentRecord> {
        return try {
            val prompt = """
                खालील मराठी मजकूर किंवा बोललेल्या वाक्यावरून शाळेच्या दाखल खारीज रजिस्टरसाठी विद्यार्थ्याची माहिती काढा.
                अंकातील तारखा DD/MM/YYYY स्वरूपात द्या. इयत्ता मराठी अंकांत द्या (उदा. १ ली, २ री, ३ री, ४ थी, ५ वी, ६ वी, ७ वी).
                मजकूर: "$spokenText"
            """.trimIndent()
            val jsonStr = runWithFallback(primaryStudentModel, fallbackStudentModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
                sb.toString()
            }
            val obj = JSONObject(jsonStr)
            val dobFmt = obj.optString("dobFormatted", "").replace('.', '/').replace('-', '/')
            val words = MarathiDateUtils.convertDDMMYYYYToMarathiWords(dobFmt)
            val curCls = obj.optString("currentClass", "१ ली").ifBlank { "१ ली" }
            Result.success(
                StudentRecord(
                    regNo = obj.optString("regNo", ""),
                    prefix = obj.optString("prefix", "कु.").ifBlank { "कु." },
                    studentName = obj.optString("studentName", ""),
                    fatherName = obj.optString("fatherName", ""),
                    motherName = obj.optString("motherName", ""),
                    parentMobile = obj.optString("parentMobile", "").filter { it.isDigit() }.take(10),
                    penId = obj.optString("penId", "").filter { it.isDigit() }.take(11),
                    aadhaar = obj.optString("aadhaar", "").filter { it.isDigit() }.take(12),
                    religion = obj.optString("religion", "हिंदू").ifBlank { "हिंदू" },
                    caste = obj.optString("caste", "कुणबी").ifBlank { "कुणबी" },
                    subCaste = obj.optString("subCaste", ""),
                    birthPlace = obj.optString("birthPlace", "सुलतानपूर").ifBlank { "सुलतानपूर" },
                    dobFormatted = dobFmt,
                    dobWords = words,
                    prevSchool = obj.optString("prevSchool", "अंगणवाडी केंद्र सुलतानपूर").ifBlank { "अंगणवाडी केंद्र सुलतानपूर" },
                    admDate = obj.optString("admDate", "").replace('.', '/').replace('-', '/'),
                    admClass = obj.optString("admClass", "१ ली").ifBlank { "१ ली" },
                    currentClass = curCls,
                    studyingSince = "इयत्ता $curCls मध्ये जून २०२६ पासून"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "parseVoiceOrTextToStudent failed", e)
            Result.failure(e)
        }
    }

    // --- 3. Multimodal General Register Photo OCR ---
    private val ocrListSchema = Schema.obj(
        properties = mapOf(
            "students" to Schema.array(
                items = studentSchema,
                description = "List of all student rows visible in the register image"
            )
        )
    )

    private fun ocrConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = ocrListSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryOcrModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = ocrConfig(ThinkingLevel.LOW))
    }

    private val fallbackOcrModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = ocrConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun extractStudentsFromRegisterPhoto(bitmap: Bitmap): Result<List<StudentRecord>> {
        return try {
            val prompt = content {
                image(bitmap)
                text(
                    """
                    You are an expert Marathi Zilla Parishad school clerk OCR assistant.
                    Extract EVERY student row visible in this General Register (दाखल खारीज रजिस्टर) photo.
                    Convert dot dates like 23.04.2017 to DD/MM/YYYY (23/04/2017). Extract 12-digit Aadhaar and 11-digit PEN ID digits cleanly.
                    """.trimIndent()
                )
            }
            val jsonStr = runWithFallback(primaryOcrModel, fallbackOcrModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
                sb.toString()
            }
            val root = JSONObject(jsonStr)
            val arr = root.getJSONArray("students")
            val list = mutableListOf<StudentRecord>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val dobFmt = o.optString("dobFormatted", "").replace('.', '/').replace('-', '/')
                val curCls = o.optString("currentClass", "१ ली").ifBlank { "१ ली" }
                list.add(
                    StudentRecord(
                        id = "ocr_${System.currentTimeMillis()}_$i",
                        regNo = o.optString("regNo", ""),
                        prefix = o.optString("prefix", "कु.").ifBlank { "कु." },
                        studentName = o.optString("studentName", ""),
                        fatherName = o.optString("fatherName", ""),
                        motherName = o.optString("motherName", ""),
                        parentMobile = o.optString("parentMobile", "").filter { it.isDigit() }.take(10),
                        penId = o.optString("penId", "").filter { it.isDigit() }.take(11),
                        aadhaar = o.optString("aadhaar", "").filter { it.isDigit() }.take(12),
                        religion = o.optString("religion", "हिंदू").ifBlank { "हिंदू" },
                        caste = o.optString("caste", ""),
                        subCaste = o.optString("subCaste", ""),
                        birthPlace = o.optString("birthPlace", "सुलतानपूर").ifBlank { "सुलतानपूर" },
                        dobFormatted = dobFmt,
                        dobWords = MarathiDateUtils.convertDDMMYYYYToMarathiWords(dobFmt),
                        prevSchool = o.optString("prevSchool", "अंगणवाडी").ifBlank { "अंगणवाडी" },
                        admDate = o.optString("admDate", "").replace('.', '/').replace('-', '/'),
                        admClass = o.optString("admClass", "१ ली").ifBlank { "१ ली" },
                        currentClass = curCls,
                        studyingSince = "इयत्ता $curCls मध्ये जून २०२६ पासून"
                    )
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "extractStudentsFromRegisterPhoto failed", e)
            Result.failure(e)
        }
    }

    // --- 4. Voice/Text to PM POSHAN Daily Entry ---
    private val poshanSchema = Schema.obj(
        properties = mapOf(
            "beneficiaries" to Schema.integer("Number of plates / students who ate meal"),
            "pat" to Schema.integer("Total enrolled strength"),
            "dayType" to Schema.enumeration(listOf("working", "govt_holiday", "other_holiday")),
            "recipeId" to Schema.string("Matching recipe ID from provided list")
        )
    )

    private fun poshanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = poshanSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryPoshanModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = poshanConfig(ThinkingLevel.LOW))
    }

    private val fallbackPoshanModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = poshanConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun parseVoiceOrTextToPoshan(
        spokenText: String,
        recipes: List<PoshanRecipe>,
        defaultPat: Int,
        defaultRecipeId: String
    ): Result<AiPoshanParsed> {
        return try {
            val recipeListStr = recipes.joinToString("\n") { "${it.id}: ${it.name}" }
            val prompt = """
                खालील मराठी वाक्यावरून शालेय पोषण आहार दैनंदिन नोंद माहिती काढा.
                उपलब्ध मेनू यादी:
                $recipeListStr
                जर पटसंख्या सांगितली नसेल तर $defaultPat वापरा. मेनू स्पष्ट नसेल तर $defaultRecipeId वापरा.
                वाक्य: "$spokenText"
            """.trimIndent()
            val jsonStr = runWithFallback(primaryPoshanModel, fallbackPoshanModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
                sb.toString()
            }
            val obj = JSONObject(jsonStr)
            Result.success(
                AiPoshanParsed(
                    beneficiaries = obj.optInt("beneficiaries", 0).coerceAtLeast(0),
                    pat = obj.optInt("pat", defaultPat).coerceAtLeast(0),
                    dayType = obj.optString("dayType", "working"),
                    recipeId = obj.optString("recipeId", defaultRecipeId)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "parseVoiceOrTextToPoshan failed", e)
            Result.failure(e)
        }
    }

    // --- 5. AI Custom Report Designer for Admin ---
    private val reportSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Report title in Marathi"),
            "subtitle" to Schema.string("Subtitle in Marathi"),
            "category" to Schema.string("Category in Marathi"),
            "orientation" to Schema.enumeration(listOf("portrait", "landscape")),
            "dataSource" to Schema.enumeration(listOf("students", "attendance", "poshan", "combined", "custom")),
            "headerNote" to Schema.string("Optional header note in Marathi"),
            "columns" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "key" to Schema.string("Short ASCII key"),
                        "label" to Schema.string("Marathi column header"),
                        "fieldType" to Schema.enumeration(listOf("text", "number", "date"))
                    )
                ),
                description = "Columns for the custom report"
            )
        )
    )

    private fun reportConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryReportModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = reportConfig(ThinkingLevel.LOW))
    }

    private val fallbackReportModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = reportConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun designCustomReportWithAi(description: String): Result<CustomReportTemplate> {
        return try {
            val prompt = """
                महाराष्ट्र जिल्हा परिषद शाळेसाठी वापरकर्त्याच्या मागणीनुसार नवीन मराठी अहवाल नमुना (Custom Report Template) तयार करा.
                माहिती स्रोत (dataSource) निवडा: students (विद्यार्थी), attendance (उपस्थिती), poshan (पोषण आहार), combined (एकत्रित), किंवा custom (स्वतंत्र नोंदी).
                जर columns मध्ये 5 पेक्षा जास्त रकाने असतील तर orientation "landscape" निवडा, नाहीतर "portrait" निवडा.
                मागणी: "$description"
            """.trimIndent()
            val jsonStr = runWithFallback(primaryReportModel, fallbackReportModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
                sb.toString()
            }
            val obj = JSONObject(jsonStr)
            val colsArr = obj.getJSONArray("columns")
            val cols = mutableListOf<CustomReportColumn>()
            for (i in 0 until colsArr.length()) {
                val c = colsArr.getJSONObject(i)
                cols.add(
                    CustomReportColumn(
                        key = c.optString("key", "col_$i"),
                        label = c.optString("label", "रकाना ${i + 1}"),
                        fieldType = c.optString("fieldType", "text")
                    )
                )
            }
            Result.success(
                CustomReportTemplate(
                    title = obj.optString("title", "नवीन शाळा अहवाल"),
                    subtitle = obj.optString("subtitle", ""),
                    category = obj.optString("category", "कस्टम अहवाल"),
                    orientation = obj.optString("orientation", "portrait"),
                    dataSource = obj.optString("dataSource", "custom"),
                    headerNote = obj.optString("headerNote", ""),
                    columns = cols
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "designCustomReportWithAi failed", e)
            Result.failure(e)
        }
    }

    // --- 6. AI Spreadsheet Column Mapper ---
    private val headerMapSchema = Schema.obj(
        properties = mapOf(
            "mappings" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "colIndex" to Schema.integer("0-based column index"),
                        "fieldKey" to Schema.string("One of: regNo, serialNo, penId, aadhaar, prefix, studentName, fatherName, motherName, parentMobile, altMobile, nationality, motherTongue, religion, caste, subCaste, birthPlace, birthTaluka, birthDistrict, dobFormatted, dobWords, prevSchool, prevClass, admDate, admClass, currentClass, academicYear, progress, conduct, leaveDate, studyingSince, leaveReason, remark, ignore")
                    )
                )
            )
        )
    )

    private fun headerMapConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = headerMapSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryHeaderModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = headerMapConfig(ThinkingLevel.LOW))
    }

    private val fallbackHeaderModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = headerMapConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun mapSheetHeadersWithAi(
        headers: List<String>,
        sampleRows: List<List<String>>
    ): Result<Map<Int, String>> {
        return try {
            val headerDesc = headers.mapIndexed { idx, h -> "$idx: $h" }.joinToString("\n")
            val sampleDesc = sampleRows.take(2).joinToString("\n") { row ->
                row.mapIndexed { idx, v -> "$idx=$v" }.joinToString(" | ")
            }
            val prompt = """
                तुम्ही शाळेच्या जनरल रजिस्टर Excel/CSV शीटचे रकाने (Columns) ओळखत आहात.
                खालील प्रत्येक रकान्याचा index कोणत्या student field शी जुळतो ते निवडा:
                Allowed fieldKey values: regNo, serialNo, penId, aadhaar, prefix, studentName, fatherName, motherName, parentMobile, altMobile, nationality, motherTongue, religion, caste, subCaste, birthPlace, birthTaluka, birthDistrict, dobFormatted, dobWords, prevSchool, prevClass, admDate, admClass, currentClass, academicYear, progress, conduct, leaveDate, studyingSince, leaveReason, remark, ignore.

                Headers:
                $headerDesc

                Sample rows:
                $sampleDesc
            """.trimIndent()

            val jsonStr = runWithFallback(primaryHeaderModel, fallbackHeaderModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk -> sb.append(chunk.text.orEmpty()) }
                sb.toString()
            }
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("mappings") ?: return Result.success(emptyMap())
            val out = mutableMapOf<Int, String>()
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val idx = item.optInt("colIndex", -1)
                val key = item.optString("fieldKey", "ignore")
                if (idx >= 0 && key.isNotBlank() && key != "ignore") {
                    out[idx] = key
                }
            }
            Result.success(out)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "mapSheetHeadersWithAi failed", e)
            Result.failure(e)
        }
    }
}
