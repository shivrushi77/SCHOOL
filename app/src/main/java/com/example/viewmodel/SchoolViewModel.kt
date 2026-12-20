package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.MarathiDateUtils
import com.example.data.AiAssistantRepository
import com.example.data.DetectedImportKind
import com.example.data.ParsedTabularSheet
import com.example.data.SchoolRepository
import com.example.data.SheetAndBackupParser
import com.example.data.SheetImportResult
import com.example.model.BhattaRegister
import com.example.model.COMMON_NORM_KEYS
import com.example.model.CustomReportColumn
import com.example.model.CustomReportTemplate
import com.example.model.DEFAULT_NORMS_1_TO_5
import com.example.model.DEFAULT_NORMS_6_TO_8
import com.example.model.DEFAULT_RECIPES
import com.example.model.DailyAttendance
import com.example.model.DownloadedPdfRecord
import com.example.model.JatvarReport
import com.example.model.POSHAN_ITEMS
import com.example.model.PULSE_NORM_KEYS
import com.example.model.PoshanConfig
import com.example.model.PoshanDayEntry
import com.example.model.PoshanMonthData
import com.example.model.PoshanMonthSummary
import com.example.model.PoshanRecipe
import com.example.model.PoshanStockEntry
import com.example.model.SavedApplication
import com.example.model.SchoolNotice
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.TeacherRecord
import com.example.model.UserRole
import com.example.pdf.FileExportHelper
import com.example.pdf.PdfGenerator
import com.example.pdf.RegisterExportEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

enum class AppScreen {
    DASHBOARD,
    SCHOOL_MANAGEMENT,
    CERTIFICATE_PREVIEW,
    POSHAN,
    ATTENDANCE,
    TEACHER_DEPT,
    BHATTA,
    JATVAR,
    AI_APPLICATIONS,
    ADMIN_REPORTS,
    BACKUP_SETTINGS,
    NOTICES_INFO
}

enum class BottomTab(val label: String) {
    HOME("मुखपृष्ठ"),
    INFO("माहिती"),
    DOWNLOADS("डाऊनलोड"),
    AI_HELP("एआय मदत"),
    SETTINGS("सेटिंग्ज")
}

class SchoolViewModel(
    private val repository: SchoolRepository,
    private val aiRepository: AiAssistantRepository,
    private val currentUserId: String,
    private val appContext: Context
) : ViewModel() {

    private val pdfGenerator = PdfGenerator(appContext)

    private val _currentScreen = MutableStateFlow(AppScreen.DASHBOARD)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _activeBottomTab = MutableStateFlow(BottomTab.HOME)
    val activeBottomTab: StateFlow<BottomTab> = _activeBottomTab.asStateFlow()

    private val _userRole = MutableStateFlow(UserRole.TEACHER)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    // --- Real-time Firestore Flows ---
    val schoolProfile: StateFlow<SchoolProfile> = repository.observeSchoolProfile(currentUserId)
        .catch { e -> handleStreamFailure(e, "शाळा माहिती") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SchoolProfile(userId = currentUserId))

    val students: StateFlow<List<StudentRecord>> = repository.observeStudents(currentUserId)
        .catch { e -> handleStreamFailure(e, "विद्यार्थी रजिस्टर") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val attendanceMap: StateFlow<Map<String, DailyAttendance>> = repository.observeAttendanceMap(currentUserId)
        .catch { e -> handleStreamFailure(e, "दैनिक उपस्थिती") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val poshanMonths: StateFlow<Map<String, PoshanMonthData>> = repository.observePoshanMonths(currentUserId)
        .catch { e -> handleStreamFailure(e, "शालेय पोषण आहार") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val poshanConfig: StateFlow<PoshanConfig> = repository.observePoshanConfig(currentUserId)
        .catch { e -> handleStreamFailure(e, "पोषण मेनू") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PoshanConfig(userId = currentUserId))

    val customReports: StateFlow<List<CustomReportTemplate>> = repository.observeCustomReports(currentUserId)
        .catch { e -> handleStreamFailure(e, "कस्टम अहवाल") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val applications: StateFlow<List<SavedApplication>> = repository.observeApplications(currentUserId)
        .catch { e -> handleStreamFailure(e, "अर्ज व पत्रे") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notices: StateFlow<List<SchoolNotice>> = repository.observeNotices(currentUserId)
        .catch { e -> handleStreamFailure(e, "सूचना व दिनविशेष") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val teachers: StateFlow<List<TeacherRecord>> = repository.observeTeachers(currentUserId)
        .catch { e -> handleStreamFailure(e, "शिक्षक विभाग") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bhattaRegisters: StateFlow<List<BhattaRegister>> = repository.observeBhattaRegisters(currentUserId)
        .catch { e -> handleStreamFailure(e, "उपस्थिती भत्ता") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val jatvarReports: StateFlow<List<JatvarReport>> = repository.observeJatvarReports(currentUserId)
        .catch { e -> handleStreamFailure(e, "जातवार अहवाल") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --- Interactive Module Selections ---
    private val _editingStudent = MutableStateFlow<StudentRecord?>(null)
    val editingStudent: StateFlow<StudentRecord?> = _editingStudent.asStateFlow()

    private val _previewStudentIds = MutableStateFlow<List<String>>(emptyList())
    val previewStudentIds: StateFlow<List<String>> = _previewStudentIds.asStateFlow()

    private val _previewCertType = MutableStateFlow("lc") // lc, bonafide, nirgam
    val previewCertType: StateFlow<String> = _previewCertType.asStateFlow()

    private val _attendanceDateIso = MutableStateFlow(MarathiDateUtils.todayIsoDate())
    val attendanceDateIso: StateFlow<String> = _attendanceDateIso.asStateFlow()

    private val _attendanceDraft = MutableStateFlow<Map<String, String>>(emptyMap())
    val attendanceDraft: StateFlow<Map<String, String>> = _attendanceDraft.asStateFlow()

    private val _absentTemplate = MutableStateFlow(
        "सस्नेह नमस्कार, जिल्हा परिषद मराठी प्राथमिक कन्या शाळा सुलतानपूर. आपली पाल्य [नाव] (इयत्ता [वर्ग]) आज दि. [तारीख] रोजी शाळेत गैरहजर आहे. कृपया शाळेशी संपर्क साधावा."
    )
    val absentTemplate: StateFlow<String> = _absentTemplate.asStateFlow()

    // PM POSHAN context
    private val _poshanClassGroup = MutableStateFlow("1to5")
    val poshanClassGroup: StateFlow<String> = _poshanClassGroup.asStateFlow()

    private val _poshanYear = MutableStateFlow(2026)
    val poshanYear: StateFlow<Int> = _poshanYear.asStateFlow()

    private val _poshanMonthZero = MutableStateFlow(11) // December 2026 default matching HTML
    val poshanMonthZero: StateFlow<Int> = _poshanMonthZero.asStateFlow()

    private val _poshanActiveDay = MutableStateFlow(1)
    val poshanActiveDay: StateFlow<Int> = _poshanActiveDay.asStateFlow()

    // Downloaded PDFs list
    private val _downloadedPdfs = MutableStateFlow<List<DownloadedPdfRecord>>(emptyList())
    val downloadedPdfs: StateFlow<List<DownloadedPdfRecord>> = _downloadedPdfs.asStateFlow()

    // AI States
    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiApplicationDraft = MutableStateFlow("")
    val aiApplicationDraft: StateFlow<String> = _aiApplicationDraft.asStateFlow()

    private val _ocrDraftStudents = MutableStateFlow<List<StudentRecord>>(emptyList())
    val ocrDraftStudents: StateFlow<List<StudentRecord>> = _ocrDraftStudents.asStateFlow()

    private val _activeCustomReport = MutableStateFlow<CustomReportTemplate?>(null)
    val activeCustomReport: StateFlow<CustomReportTemplate?> = _activeCustomReport.asStateFlow()

    // Sheet & Backup Import States
    private val _importLoading = MutableStateFlow(false)
    val importLoading: StateFlow<Boolean> = _importLoading.asStateFlow()

    private val _stagedSheetImport = MutableStateFlow<SheetImportResult?>(null)
    val stagedSheetImport: StateFlow<SheetImportResult?> = _stagedSheetImport.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedInitialStudentsIfEmpty()
            repository.seedInitialTeachersIfEmpty()
            repository.seedInitialBhattaIfEmpty()
            repository.seedInitialJatvarIfEmpty()
        }
        refreshDownloadedPdfs()
    }

    private fun handleStreamFailure(e: Throwable, section: String) {
        val firestoreError = generateSequence(e) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && e is CancellationException) throw e
        _syncError.value = "$section सिंक त्रुटी: ${firestoreError?.localizedMessage ?: e.localizedMessage}"
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Navigation & Role ---
    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
        _activeBottomTab.value = when (screen) {
            AppScreen.DASHBOARD -> BottomTab.HOME
            AppScreen.NOTICES_INFO -> BottomTab.INFO
            AppScreen.AI_APPLICATIONS -> BottomTab.AI_HELP
            AppScreen.BACKUP_SETTINGS -> BottomTab.SETTINGS
            else -> BottomTab.HOME
        }
        if (screen == AppScreen.ATTENDANCE) {
            loadAttendanceDraftForDate(_attendanceDateIso.value)
        }
    }

    fun selectBottomTab(tab: BottomTab) {
        _activeBottomTab.value = tab
        _currentScreen.value = when (tab) {
            BottomTab.HOME -> AppScreen.DASHBOARD
            BottomTab.INFO -> AppScreen.NOTICES_INFO
            BottomTab.DOWNLOADS -> {
                refreshDownloadedPdfs()
                AppScreen.DASHBOARD // Downloads view rendered inside Dashboard shell or tab
            }
            BottomTab.AI_HELP -> AppScreen.AI_APPLICATIONS
            BottomTab.SETTINGS -> AppScreen.BACKUP_SETTINGS
        }
    }

    fun setRole(role: UserRole) {
        _userRole.value = role
        showToast(if (role == UserRole.ADMIN) "अ‍ॅडमिन मोड सक्रिय झाला" else "शिक्षक मोड सक्रिय झाला")
    }

    fun verifyAdminPin(pin: String): Boolean {
        val expected = schoolProfile.value.adminPin.ifBlank { "1234" }
        return if (pin.trim() == expected) {
            _userRole.value = UserRole.ADMIN
            showToast("अ‍ॅडमिन लॉगिन यशस्वी!")
            true
        } else {
            showToast("चुकीचा अ‍ॅडमिन पिन! (मूळ पिन: $expected)")
            false
        }
    }

    // --- School Profile ---
    fun saveSchoolProfile(updated: SchoolProfile) {
        viewModelScope.launch {
            val res = repository.saveSchoolProfile(updated)
            if (res.isSuccess) showToast("शाळेची माहिती क्लाउडवर सेव्ह व सिंक झाली!")
            else showToast("माहिती सेव्ह करताना त्रुटी आली.")
        }
    }

    // --- Student Register & Certificates ---
    fun startNewStudentForm() {
        val nextSer = (students.value.size + 1).toString().padStart(2, '0')
        val nextReg = ((students.value.mapNotNull { it.regNo.toIntOrNull() }.maxOrNull() ?: 3098) + 1).toString()
        val p = schoolProfile.value
        _editingStudent.value = StudentRecord(
            regNo = nextReg,
            serialNo = nextSer,
            birthTaluka = p.taluka,
            birthDistrict = p.district,
            issuePlace = p.kendra.ifBlank { "सुलतानपूर" },
            issueDate = MarathiDateUtils.todayDDMMYYYY()
        )
    }

    fun startEditStudent(student: StudentRecord) {
        _editingStudent.value = student
    }

    fun clearEditingStudent() {
        _editingStudent.value = null
    }

    fun saveStudent(student: StudentRecord, onSaved: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            val res = repository.saveStudent(student)
            res.onSuccess { docId ->
                _editingStudent.value = null
                showToast("${student.studentName} ची माहिती सेव्ह व सिंक झाली!")
                onSaved?.invoke(docId)
            }.onFailure {
                showToast("विद्यार्थी माहिती सेव्ह करताना त्रुटी आली.")
            }
        }
    }

    fun deleteStudent(student: StudentRecord) {
        viewModelScope.launch {
            val res = repository.deleteStudent(student.id)
            if (res.isSuccess) showToast("${student.studentName} ची नोंद काढून टाकली.")
            else showToast("नोंद हटवताना त्रुटी आली.")
        }
    }

    fun openCertificatePreview(studentIds: List<String>, certType: String) {
        _previewStudentIds.value = studentIds
        _previewCertType.value = certType
        _currentScreen.value = AppScreen.CERTIFICATE_PREVIEW
    }

    // --- Attendance + Cross-Module Sync ---
    fun setAttendanceDate(isoDate: String) {
        _attendanceDateIso.value = isoDate
        loadAttendanceDraftForDate(isoDate)
    }

    private fun loadAttendanceDraftForDate(isoDate: String) {
        val saved = attendanceMap.value[isoDate]?.records ?: emptyMap()
        val activeStudents = students.value.filter { it.leaveDate.isBlank() }
        val merged = activeStudents.associate { stu ->
            stu.id to (saved[stu.id] ?: "P")
        }
        _attendanceDraft.value = merged
    }

    fun toggleStudentAttendance(studentId: String, status: String) {
        _attendanceDraft.value = _attendanceDraft.value.toMutableMap().apply {
            put(studentId, status)
        }
    }

    fun markAllPresent(filteredIds: List<String>) {
        _attendanceDraft.value = _attendanceDraft.value.toMutableMap().apply {
            filteredIds.forEach { put(it, "P") }
        }
    }

    fun saveAttendanceToCloud(alsoSendToPoshan: Boolean = false) {
        val draft = _attendanceDraft.value
        val dateIso = _attendanceDateIso.value
        val present = draft.values.count { it == "P" }
        val absent = draft.values.count { it == "A" }
        viewModelScope.launch {
            val res = repository.saveAttendance(
                DailyAttendance(
                    id = dateIso,
                    dateKey = dateIso,
                    records = draft,
                    presentCount = present,
                    absentCount = absent
                )
            )
            if (res.isSuccess) {
                showToast("दि. ${MarathiDateUtils.formatIsoToDDMMYYYY(dateIso)} ची हजेरी सेव्ह झाली! (हजर: $present, गैरहजर: $absent)")
                if (alsoSendToPoshan) {
                    syncAttendanceDateToPoshanInternal(dateIso, draft)
                }
            } else {
                showToast("हजेरी सेव्ह करताना त्रुटी आली.")
            }
        }
    }

    fun updateAbsentTemplate(newTemplate: String) {
        _absentTemplate.value = newTemplate
    }

    fun formatAbsentMessage(student: StudentRecord): String {
        val dateFmt = MarathiDateUtils.formatIsoToDDMMYYYY(_attendanceDateIso.value)
        return _absentTemplate.value
            .replace("[नाव]", student.studentName)
            .replace("[वर्ग]", student.currentClass)
            .replace("[तारीख]", dateFmt)
    }

    // Intercommunication: Attendance -> PM POSHAN
    fun syncSelectedDateAttendanceToPoshan() {
        val dateIso = _attendanceDateIso.value
        val draft = _attendanceDraft.value
        viewModelScope.launch {
            syncAttendanceDateToPoshanInternal(dateIso, draft)
        }
    }

    private suspend fun syncAttendanceDateToPoshanInternal(isoDate: String, draft: Map<String, String>) {
        val parts = isoDate.split('-')
        if (parts.size != 3) return
        val y = parts[0].toIntOrNull() ?: return
        val mZero = (parts[1].toIntOrNull() ?: return) - 1
        val dNum = parts[2].toIntOrNull() ?: return

        val allStudents = students.value.associateBy { it.id }
        val p1to5Classes = setOf("१ ली", "२ री", "३ री", "४ थी", "५ वी")
        var count1to5 = 0
        var count6to8 = 0
        var pat1to5 = 0
        var pat6to8 = 0

        draft.forEach { (sid, status) ->
            val cls = allStudents[sid]?.currentClass ?: "१ ली"
            if (cls in p1to5Classes) {
                pat1to5++
                if (status == "P") count1to5++
            } else {
                pat6to8++
                if (status == "P") count6to8++
            }
        }

        // Update 1to5
        val key15 = "${y}_${mZero}_1to5"
        val m15 = ensurePoshanMonth(key15)
        val existing15 = m15.days[dNum.toString()] ?: PoshanDayEntry(day = dNum, dow = MarathiDateUtils.dayOfWeekIndex(y, mZero, dNum))
        if (existing15.dow != 0) {
            val updatedDay = existing15.copy(
                type = "working",
                pat = if (pat1to5 > 0) pat1to5 else schoolProfile.value.pat1to5,
                beneficiaries = count1to5,
                savedFlag = true
            )
            repository.savePoshanMonth(m15.copy(days = m15.days + (dNum.toString() to updatedDay)))
        }

        // Update 6to8 if applicable
        if (pat6to8 > 0 || schoolProfile.value.pat6to8 > 0) {
            val key68 = "${y}_${mZero}_6to8"
            val m68 = ensurePoshanMonth(key68)
            val existing68 = m68.days[dNum.toString()] ?: PoshanDayEntry(day = dNum, dow = MarathiDateUtils.dayOfWeekIndex(y, mZero, dNum))
            if (existing68.dow != 0) {
                val updatedDay = existing68.copy(
                    type = "working",
                    pat = if (pat6to8 > 0) pat6to8 else schoolProfile.value.pat6to8,
                    beneficiaries = count6to8,
                    savedFlag = true
                )
                repository.savePoshanMonth(m68.copy(days = m68.days + (dNum.toString() to updatedDay)))
            }
        }

        _poshanYear.value = y
        _poshanMonthZero.value = mZero
        _poshanActiveDay.value = dNum
        showToast("उपस्थिती (${count1to5 + count6to8} विद्यार्थी) शालेय पोषण आहारात जोडली गेली!")
    }

    fun pullTodayAttendanceIntoActivePoshanDay(): Pair<Int, Int>? {
        val y = _poshanYear.value
        val mZero = _poshanMonthZero.value
        val d = _poshanActiveDay.value
        val cg = _poshanClassGroup.value
        val iso = String.format(Locale.US, "%04d-%02d-%02d", y, mZero + 1, d)
        val dayAtt = attendanceMap.value[iso]
        val records = dayAtt?.records ?: if (iso == _attendanceDateIso.value) _attendanceDraft.value else null
        if (records.isNullOrEmpty()) {
            showToast("दि. ${MarathiDateUtils.formatIsoToDDMMYYYY(iso)} साठी उपस्थिती नोंद आढळली नाही.")
            return null
        }
        val stuMap = students.value.associateBy { it.id }
        val p1to5Classes = setOf("१ ली", "२ री", "३ री", "४ थी", "५ वी")
        var pat = 0
        var pres = 0
        records.forEach { (sid, st) ->
            val cls = stuMap[sid]?.currentClass ?: "१ ली"
            val match = if (cg == "1to5") cls in p1to5Classes else cls !in p1to5Classes
            if (match) {
                pat++
                if (st == "P") pres++
            }
        }
        showToast("उपस्थितीमधून पट: $pat, हजर ताट: $pres मिळाले!")
        return pat to pres
    }

    // --- PM POSHAN Engine ---
    fun setPoshanContext(classGroup: String, year: Int, monthZero: Int) {
        _poshanClassGroup.value = classGroup
        _poshanYear.value = year
        _poshanMonthZero.value = monthZero
        val dim = MarathiDateUtils.daysInMonth(year, monthZero)
        if (_poshanActiveDay.value > dim) _poshanActiveDay.value = 1
    }

    fun setPoshanActiveDay(day: Int) {
        _poshanActiveDay.value = day
    }

    fun currentPoshanMonthKey(): String =
        "${_poshanYear.value}_${_poshanMonthZero.value}_${_poshanClassGroup.value}"

    private fun recipeByPattern(y: Int, mZero: Int, d: Int, dow: Int, cfg: PoshanConfig): PoshanRecipe? {
        if (dow == 0) return null
        val wk = MarathiDateUtils.weekNumberInMonth(d)
        val targetWeek = if (cfg.weekPattern == "same_all") 1 else if (wk % 2 == 1) 1 else 2
        val list = cfg.recipes.ifEmpty { DEFAULT_RECIPES }
        return list.find { it.week == targetWeek && it.dow == dow } ?: list.firstOrNull()
    }

    fun ensurePoshanMonth(key: String): PoshanMonthData {
        poshanMonths.value[key]?.let { existing ->
            if (existing.days.isNotEmpty()) return existing
        }
        val parts = key.split('_')
        val y = parts.getOrNull(0)?.toIntOrNull() ?: _poshanYear.value
        val mZero = parts.getOrNull(1)?.toIntOrNull() ?: _poshanMonthZero.value
        val cg = parts.getOrNull(2) ?: _poshanClassGroup.value
        val cfg = poshanConfig.value
        val dim = MarathiDateUtils.daysInMonth(y, mZero)
        val defPat = if (cg == "1to5") schoolProfile.value.pat1to5 else schoolProfile.value.pat6to8

        val daysMap = LinkedHashMap<String, PoshanDayEntry>()
        for (d in 1..dim) {
            val dow = MarathiDateUtils.dayOfWeekIndex(y, mZero, d)
            val isSun = dow == 0
            val rec = recipeByPattern(y, mZero, d, dow, cfg)
            daysMap[d.toString()] = PoshanDayEntry(
                day = d,
                dow = dow,
                type = if (isSun) "sunday" else "working",
                pat = defPat,
                beneficiaries = 0,
                recipeId = if (isSun) "" else (rec?.id ?: "w1d1"),
                savedFlag = false
            )
        }
        val stockMap = POSHAN_ITEMS.associate { it.key to PoshanStockEntry(0.0, 0.0) }
        return PoshanMonthData(
            id = key,
            monthKey = key,
            stock = stockMap,
            days = daysMap,
            demandDays = 20
        )
    }

    fun calcDayUsage(day: PoshanDayEntry, classGroup: String): Pair<Map<String, Double>, Double> {
        if (!day.savedFlag || day.type != "working" || day.beneficiaries <= 0) {
            return emptyMap<String, Double>() to 0.0
        }
        val cfg = poshanConfig.value
        val recipes = cfg.recipes.ifEmpty { DEFAULT_RECIPES }
        val rec = recipes.find { it.id == day.recipeId } ?: recipes.first()
        val norms = if (classGroup == "1to5") rec.p1 else rec.p2
        val rate = if (classGroup == "1to5") schoolProfile.value.rate1to5 else schoolProfile.value.rate6to8
        val ben = day.beneficiaries

        val mats = mutableMapOf<String, Double>()
        POSHAN_ITEMS.forEach { it ->
            val gm = norms[it.key] ?: 0.0
            mats[it.key] = if (it.riceFlag) ((ben * gm) / 1000.0) else (ben * gm)
        }
        val fund = ((ben * rate) * 100.0).roundToInt() / 100.0
        return mats to fund
    }

    fun computeMonthSummary(key: String): PoshanMonthSummary {
        val cg = key.split('_').getOrNull(2) ?: "1to5"
        val mData = ensurePoshanMonth(key)
        var cookedDays = 0
        var workingDays = 0
        var totalPlates = 0
        var totalFund = 0.0
        val usedKg = POSHAN_ITEMS.associate { it.key to 0.0 }.toMutableMap()

        mData.days.values.forEach { d ->
            if (d.savedFlag && d.type == "working") {
                workingDays++
                if (d.beneficiaries > 0) {
                    cookedDays++
                    totalPlates += d.beneficiaries
                    val (mats, fund) = calcDayUsage(d, cg)
                    totalFund += fund
                    POSHAN_ITEMS.forEach { it ->
                        val kgVal = if (it.riceFlag) (mats[it.key] ?: 0.0) else ((mats[it.key] ?: 0.0) / 1000.0)
                        usedKg[it.key] = (usedKg[it.key] ?: 0.0) + kgVal
                    }
                }
            }
        }
        val riceOp = mData.stock["rice"]?.opening ?: 0.0
        val riceRec = mData.stock["rice"]?.received ?: 0.0
        val remRice = (riceOp + riceRec) - (usedKg["rice"] ?: 0.0)
        val fundTot = mData.fundOp + mData.fundRec
        val remFund = fundTot - totalFund

        return PoshanMonthSummary(
            cookedDays = cookedDays,
            workingDays = workingDays,
            totalPlates = totalPlates,
            totalFund = totalFund,
            usedKg = usedKg,
            remRice = remRice,
            remFund = remFund
        )
    }

    fun savePoshanDay(dayEntry: PoshanDayEntry) {
        val key = currentPoshanMonthKey()
        val mData = ensurePoshanMonth(key)
        val updatedDays = mData.days.toMutableMap().apply {
            put(dayEntry.day.toString(), dayEntry.copy(savedFlag = true))
        }
        viewModelScope.launch {
            val res = repository.savePoshanMonth(mData.copy(days = updatedDays))
            if (res.isSuccess) showToast("${dayEntry.day} तारखेची पोषण नोंद सेव्ह झाली!")
            else showToast("नोंद सेव्ह करताना त्रुटी आली.")
        }
    }

    fun deletePoshanDay(dayNum: Int) {
        val key = currentPoshanMonthKey()
        val mData = ensurePoshanMonth(key)
        val existing = mData.days[dayNum.toString()] ?: return
        val updatedDays = mData.days.toMutableMap().apply {
            put(dayNum.toString(), existing.copy(savedFlag = false, beneficiaries = 0))
        }
        viewModelScope.launch {
            val res = repository.savePoshanMonth(mData.copy(days = updatedDays))
            if (res.isSuccess) showToast("$dayNum तारखेची नोंद काढून टाकली.")
        }
    }

    fun addCurrentSundayIfNeeded() {
        val key = currentPoshanMonthKey()
        val mData = ensurePoshanMonth(key)
        val active = mData.days[_poshanActiveDay.value.toString()]
        val target = if (active != null && active.dow == 0) active
        else mData.days.values.sortedBy { it.day }.firstOrNull { it.dow == 0 && !it.savedFlag }
        if (target == null) {
            showToast("सर्व रविवार आधीच नोंदवले गेले आहेत.")
            return
        }
        val updatedDays = mData.days.toMutableMap().apply {
            put(target.day.toString(), target.copy(type = "sunday", beneficiaries = 0, savedFlag = true))
        }
        viewModelScope.launch {
            val res = repository.savePoshanMonth(mData.copy(days = updatedDays))
            if (res.isSuccess) showToast("${target.day} तारखेचा रविवार सुट्टी नोंद जोडली!")
        }
    }

    fun savePoshanStock(updatedMonth: PoshanMonthData) {
        viewModelScope.launch {
            val res = repository.savePoshanMonth(updatedMonth)
            if (res.isSuccess) showToast("साठा व अनुदान माहिती सेव्ह झाली!")
            else showToast("साठा सेव्ह करताना त्रुटी आली.")
        }
    }

    fun carryForwardToNextMonth() {
        val cg = _poshanClassGroup.value
        val y = _poshanYear.value
        val m = _poshanMonthZero.value
        val currKey = "${y}_${m}_$cg"
        val currData = ensurePoshanMonth(currKey)
        val currSum = computeMonthSummary(currKey)

        var nm = m + 1
        var ny = y
        if (nm > 11) { nm = 0; ny++ }
        val nextKey = "${ny}_${nm}_$cg"
        val nextData = ensurePoshanMonth(nextKey)

        val newStock = nextData.stock.toMutableMap()
        POSHAN_ITEMS.forEach { it ->
            val st = currData.stock[it.key]
            val rem = ((st?.opening ?: 0.0) + (st?.received ?: 0.0)) - (currSum.usedKg[it.key] ?: 0.0)
            val prevNext = newStock[it.key] ?: PoshanStockEntry()
            newStock[it.key] = prevNext.copy(opening = rem.coerceAtLeast(0.0))
        }
        viewModelScope.launch {
            val res = repository.savePoshanMonth(nextData.copy(stock = newStock, fundOp = currSum.remFund))
            if (res.isSuccess) showToast("${MarathiDateUtils.MONTHS_MR[nm]} $ny मध्ये शिल्लक साठा पाठवला!")
        }
    }

    fun carryForwardFromPrevMonth() {
        val cg = _poshanClassGroup.value
        val y = _poshanYear.value
        val m = _poshanMonthZero.value
        var pm = m - 1
        var py = y
        if (pm < 0) { pm = 11; py-- }
        val prevKey = "${py}_${pm}_$cg"
        val prevData = poshanMonths.value[prevKey]
        if (prevData == null) {
            showToast("मागील महिन्याचा (${MarathiDateUtils.MONTHS_MR[pm]} $py) डेटा सापडला नाही.")
            return
        }
        val prevSum = computeMonthSummary(prevKey)
        val currKey = currentPoshanMonthKey()
        val currData = ensurePoshanMonth(currKey)
        val newStock = currData.stock.toMutableMap()
        POSHAN_ITEMS.forEach { it ->
            val st = prevData.stock[it.key]
            val rem = ((st?.opening ?: 0.0) + (st?.received ?: 0.0)) - (prevSum.usedKg[it.key] ?: 0.0)
            val prevCurr = newStock[it.key] ?: PoshanStockEntry()
            newStock[it.key] = prevCurr.copy(opening = rem.coerceAtLeast(0.0))
        }
        viewModelScope.launch {
            val res = repository.savePoshanMonth(currData.copy(stock = newStock, fundOp = prevSum.remFund))
            if (res.isSuccess) showToast("मागील महिन्याची अखेर शिल्लक चालू महिन्यात आणली!")
        }
    }

    fun savePoshanConfig(config: PoshanConfig, alsoApplyCycle: Boolean = false) {
        viewModelScope.launch {
            val res = repository.savePoshanConfig(config)
            if (res.isSuccess) {
                if (alsoApplyCycle && config.weekPattern != "custom_manual") {
                    val key = currentPoshanMonthKey()
                    val mData = ensurePoshanMonth(key)
                    val y = _poshanYear.value
                    val mZero = _poshanMonthZero.value
                    val updatedDays = mData.days.mapValues { (_, d) ->
                        if (d.dow == 0) d else {
                            val rec = recipeByPattern(y, mZero, d.day, d.dow, config)
                            d.copy(recipeId = rec?.id ?: d.recipeId)
                        }
                    }
                    repository.savePoshanMonth(mData.copy(days = updatedDays))
                }
                showToast("मेनू व प्रमाण मास्टर सेव्ह झाले!")
            }
        }
    }

    fun applyShortcutMasterToRecipes(norms: Map<String, Double>, classGroup: String) {
        val cfg = poshanConfig.value
        val updatedRecipes = cfg.recipes.map { r ->
            val targetMap = (if (classGroup == "1to5") r.p1 else r.p2).toMutableMap()
            COMMON_NORM_KEYS.forEach { k -> targetMap[k] = norms[k] ?: 0.0 }
            PULSE_NORM_KEYS.forEach { k ->
                targetMap[k] = if (r.mainPulses.contains(k)) (norms[k] ?: 0.0) else 0.0
            }
            if (classGroup == "1to5") r.copy(p1 = targetMap) else r.copy(p2 = targetMap)
        }
        val newCfg = if (classGroup == "1to5") {
            cfg.copy(masterNorms1to5 = norms, recipes = updatedRecipes)
        } else {
            cfg.copy(masterNorms6to8 = norms, recipes = updatedRecipes)
        }
        savePoshanConfig(newCfg)
    }

    fun resetPoshanRecipesToDefault() {
        val reset = PoshanConfig(
            userId = currentUserId,
            weekPattern = poshanConfig.value.weekPattern,
            masterNorms1to5 = DEFAULT_NORMS_1_TO_5,
            masterNorms6to8 = DEFAULT_NORMS_6_TO_8,
            recipes = DEFAULT_RECIPES
        )
        savePoshanConfig(reset)
    }

    // --- PDF Generation & Exports ---
    fun refreshDownloadedPdfs() {
        _downloadedPdfs.value = FileExportHelper.listCachedPdfRecords(appContext)
    }

    suspend fun generateCertificatePdfFile(certType: String, studentList: List<StudentRecord>): File? {
        if (studentList.isEmpty()) return null
        val file = withContext(Dispatchers.IO) {
            val profile = schoolProfile.value
            when (certType) {
                "lc" -> pdfGenerator.generateLeavingCertificatePdf(profile, studentList.first())
                "bonafide" -> pdfGenerator.generateBonafidePdf(profile, studentList.first())
                else -> pdfGenerator.generatePraveshNirgamPdf(profile, studentList)
            }
        }
        refreshDownloadedPdfs()
        return file
    }

    suspend fun generatePoshanPdfFile(reportType: String, orientation: String): File {
        val cg = _poshanClassGroup.value
        val y = _poshanYear.value
        val mZero = _poshanMonthZero.value
        val key = "${y}_${mZero}_$cg"
        val k1 = "${y}_${mZero}_1to5"
        val k2 = "${y}_${mZero}_6to8"
        val file = withContext(Dispatchers.IO) {
            pdfGenerator.generatePoshanReportPdf(
                reportType = reportType,
                orientation = orientation,
                profile = schoolProfile.value,
                classGroup = cg,
                year = y,
                monthZeroBased = mZero,
                monthData = ensurePoshanMonth(key),
                summary = computeMonthSummary(key),
                config = poshanConfig.value,
                monthData1to5 = ensurePoshanMonth(k1),
                summary1to5 = computeMonthSummary(k1),
                monthData6to8 = ensurePoshanMonth(k2),
                summary6to8 = computeMonthSummary(k2),
                dayUsageCalculator = ::calcDayUsage
            )
        }
        refreshDownloadedPdfs()
        return file
    }

    suspend fun generateApplicationPdfFile(app: SavedApplication): File {
        val file = withContext(Dispatchers.IO) {
            pdfGenerator.generateApplicationPdf(schoolProfile.value, app)
        }
        refreshDownloadedPdfs()
        return file
    }

    suspend fun generateCustomReportPdfFile(template: CustomReportTemplate): File {
        val resolvedRows = resolveCustomReportRows(template)
        val file = withContext(Dispatchers.IO) {
            pdfGenerator.generateCustomReportPdf(schoolProfile.value, template, resolvedRows)
        }
        refreshDownloadedPdfs()
        return file
    }

    fun downloadAndSavePdf(file: File) {
        val res = FileExportHelper.saveFileToDownloads(appContext, file, file.name, "application/pdf")
        if (res.isSuccess) showToast("PDF डाऊनलोड फोल्डरमध्ये सेव्ह झाला: ${file.name}")
        else showToast("PDF सेव्ह करताना त्रुटी आली.")
    }

    fun sharePdf(file: File) {
        FileExportHelper.shareFile(appContext, file, "application/pdf", "PDF शेअर करा")
    }

    fun openPdf(file: File) {
        FileExportHelper.openPdfFile(appContext, file)
    }

    fun openCachedPdfByName(fileName: String) {
        val f = File(FileExportHelper.getPdfCacheDir(appContext), fileName)
        if (f.exists()) openPdf(f) else showToast("फाईल सापडली नाही.")
    }

    fun shareCachedPdfByName(fileName: String) {
        val f = File(FileExportHelper.getPdfCacheDir(appContext), fileName)
        if (f.exists()) sharePdf(f) else showToast("फाईल सापडली नाही.")
    }

    fun downloadCachedPdfByName(fileName: String) {
        val f = File(FileExportHelper.getPdfCacheDir(appContext), fileName)
        if (f.exists()) downloadAndSavePdf(f) else showToast("फाईल सापडली नाही.")
    }

    // --- Cross-Module Custom Report Row Resolver ---
    fun resolveCustomReportRows(template: CustomReportTemplate): List<Map<String, String>> {
        if (template.rows.isNotEmpty() && template.dataSource == "custom") {
            return template.rows
        }
        val cols = template.columns
        return when (template.dataSource) {
            "students" -> {
                students.value.mapIndexed { idx, s ->
                    cols.associate { col ->
                        val v = when (col.key.lowercase()) {
                            "sr", "srno", "no" -> (idx + 1).toString()
                            "regno", "reg" -> s.regNo
                            "name", "studentname" -> s.studentName
                            "class", "currentclass", "std" -> s.currentClass
                            "dob", "dobformatted" -> s.dobFormatted
                            "caste" -> listOf(s.caste, s.subCaste).filter { it.isNotBlank() }.joinToString(" ")
                            "mobile", "parentmobile", "phone" -> s.parentMobile
                            "aadhaar" -> s.aadhaar
                            "pen", "penid" -> s.penId
                            "mother", "mothername" -> s.motherName
                            "father", "fathername" -> s.fatherName
                            else -> template.rows.getOrNull(idx)?.get(col.key) ?: s.remark
                        }
                        col.key to v
                    }
                }
            }
            "attendance" -> {
                val dateIso = _attendanceDateIso.value
                val att = attendanceMap.value[dateIso]?.records ?: _attendanceDraft.value
                students.value.filter { it.leaveDate.isBlank() }.mapIndexed { idx, s ->
                    val status = if (att[s.id] == "A") "गैरहजर" else "हजर"
                    cols.associate { col ->
                        val v = when (col.key.lowercase()) {
                            "sr", "srno", "no" -> (idx + 1).toString()
                            "regno", "reg" -> s.regNo
                            "name", "studentname" -> s.studentName
                            "class", "currentclass", "std" -> s.currentClass
                            "date" -> MarathiDateUtils.formatIsoToDDMMYYYY(dateIso)
                            "status", "attendance" -> status
                            "mobile", "parentmobile" -> s.parentMobile
                            else -> status
                        }
                        col.key to v
                    }
                }
            }
            "poshan" -> {
                val key = currentPoshanMonthKey()
                val mData = ensurePoshanMonth(key)
                val sum = computeMonthSummary(key)
                POSHAN_ITEMS.mapIndexed { idx, it ->
                    val st = mData.stock[it.key]
                    val op = st?.opening ?: 0.0
                    val rec = st?.received ?: 0.0
                    val used = sum.usedKg[it.key] ?: 0.0
                    val rem = op + rec - used
                    cols.associate { col ->
                        val v = when (col.key.lowercase()) {
                            "sr", "srno", "no" -> (idx + 1).toString()
                            "item", "name" -> it.name
                            "opening" -> String.format(Locale.US, "%.3f", op)
                            "received" -> String.format(Locale.US, "%.3f", rec)
                            "used" -> String.format(Locale.US, "%.3f", used)
                            "balance", "rem" -> String.format(Locale.US, "%.3f", rem)
                            else -> String.format(Locale.US, "%.3f", rem)
                        }
                        col.key to v
                    }
                }
            }
            "combined" -> {
                val pSum = computeMonthSummary(currentPoshanMonthKey())
                val att = attendanceMap.value[_attendanceDateIso.value]
                listOf(
                    mapOf(
                        cols.getOrNull(0)?.key.orEmpty().ifBlank { "metric" } to "एकूण रजिस्टर विद्यार्थी",
                        cols.getOrNull(1)?.key.orEmpty().ifBlank { "value" } to "${students.value.size} (सक्रिय: ${students.value.count { it.leaveDate.isBlank() }})"
                    ),
                    mapOf(
                        cols.getOrNull(0)?.key.orEmpty().ifBlank { "metric" } to "दैनिक उपस्थिती (${MarathiDateUtils.formatIsoToDDMMYYYY(_attendanceDateIso.value)})",
                        cols.getOrNull(1)?.key.orEmpty().ifBlank { "value" } to "हजर: ${att?.presentCount ?: _attendanceDraft.value.values.count { it == "P" }}, गैरहजर: ${att?.absentCount ?: _attendanceDraft.value.values.count { it == "A" }}"
                    ),
                    mapOf(
                        cols.getOrNull(0)?.key.orEmpty().ifBlank { "metric" } to "पोषण आहार मासिक ताट व शिल्लक तांदूळ",
                        cols.getOrNull(1)?.key.orEmpty().ifBlank { "value" } to "ताट: ${pSum.totalPlates} | शिल्लक तांदूळ: ${String.format(Locale.US, "%.3f", pSum.remRice)} kg | शिल्लक अनुदान: ₹${String.format(Locale.US, "%.2f", pSum.remFund)}"
                    )
                )
            }
            else -> template.rows
        }
    }

    // --- Custom Reports CRUD ---
    fun saveCustomReport(template: CustomReportTemplate) {
        viewModelScope.launch {
            val res = repository.saveCustomReport(template)
            if (res.isSuccess) showToast("कस्टम अहवाल '${template.title}' सेव्ह झाला!")
            else showToast("अहवाल सेव्ह करताना त्रुटी आली.")
        }
    }

    fun deleteCustomReport(reportId: String) {
        viewModelScope.launch {
            val res = repository.deleteCustomReport(reportId)
            if (res.isSuccess) showToast("अहवाल काढून टाकला.")
        }
    }

    fun setActiveCustomReport(template: CustomReportTemplate?) {
        _activeCustomReport.value = template
    }

    // --- AI Actions ---
    fun fillStudentFromVoiceOrText(spokenText: String, onSuccess: (StudentRecord) -> Unit) {
        viewModelScope.launch {
            _aiLoading.value = true
            val res = aiRepository.parseVoiceOrTextToStudent(spokenText)
            _aiLoading.value = false
            res.onSuccess { parsed ->
                val p = schoolProfile.value
                val nextReg = parsed.regNo.ifBlank {
                    ((students.value.mapNotNull { it.regNo.toIntOrNull() }.maxOrNull() ?: 3098) + 1).toString()
                }
                val enriched = parsed.copy(
                    regNo = nextReg,
                    serialNo = (students.value.size + 1).toString().padStart(2, '0'),
                    birthTaluka = p.taluka,
                    birthDistrict = p.district,
                    issuePlace = p.kendra,
                    issueDate = MarathiDateUtils.todayDDMMYYYY()
                )
                _editingStudent.value = enriched
                showToast("AI ने बोललेली माहिती फॉर्ममध्ये भरली आहे! कृपया तपासून सेव्ह करा.")
                onSuccess(enriched)
            }.onFailure { err ->
                showToast("AI माहिती प्रक्रिया त्रुटी: ${err.localizedMessage}")
            }
        }
    }

    fun extractStudentsFromPhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _aiLoading.value = true
            val res = aiRepository.extractStudentsFromRegisterPhoto(bitmap)
            _aiLoading.value = false
            res.onSuccess { list ->
                if (list.isEmpty()) {
                    showToast("फोटोमध्ये स्पष्ट नोंदी सापडल्या नाहीत.")
                } else {
                    _ocrDraftStudents.value = list
                    showToast("फोटोमधून ${list.size} विद्यार्थ्यांच्या नोंदी ओळखल्या! तपासून सेव्ह करा.")
                }
            }.onFailure { err ->
                showToast("फोटो OCR त्रुटी: ${err.localizedMessage}")
            }
        }
    }

    fun clearOcrDraft() {
        _ocrDraftStudents.value = emptyList()
    }

    fun saveAllOcrStudents() {
        val list = _ocrDraftStudents.value
        if (list.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            list.forEach { stu ->
                if (stu.studentName.isNotBlank()) {
                    if (repository.saveStudent(stu).isSuccess) count++
                }
            }
            _ocrDraftStudents.value = emptyList()
            showToast("$count विद्यार्थ्यांच्या OCR नोंदी रजिस्टरमध्ये सेव्ह झाल्या!")
        }
    }

    fun fillPoshanFromVoiceOrText(spokenText: String, onParsed: (Int, Int, String, String) -> Unit) {
        val cfg = poshanConfig.value
        val defPat = if (_poshanClassGroup.value == "1to5") schoolProfile.value.pat1to5 else schoolProfile.value.pat6to8
        val mData = ensurePoshanMonth(currentPoshanMonthKey())
        val activeEntry = mData.days[_poshanActiveDay.value.toString()]
        val defRec = activeEntry?.recipeId?.ifBlank { "w1d1" } ?: "w1d1"
        viewModelScope.launch {
            _aiLoading.value = true
            val res = aiRepository.parseVoiceOrTextToPoshan(spokenText, cfg.recipes, defPat, defRec)
            _aiLoading.value = false
            res.onSuccess { parsed ->
                onParsed(parsed.beneficiaries, parsed.pat, parsed.dayType, parsed.recipeId)
                showToast("AI ने ताट संख्या (${parsed.beneficiaries}) व मेनू भरला!")
            }.onFailure { err ->
                showToast("AI त्रुटी: ${err.localizedMessage}")
            }
        }
    }

    fun buildLiveSchoolContextForAi(): String {
        val p = schoolProfile.value
        val stuCount = students.value.size
        val activeCount = students.value.count { it.leaveDate.isBlank() }
        val todayAtt = attendanceMap.value[_attendanceDateIso.value]
        val pSum = computeMonthSummary(currentPoshanMonthKey())
        return """
            शाळेचे नाव: ${p.schoolName}
            UDISE: ${p.udise}, केंद्र: ${p.kendra}, ता.: ${p.taluka}, जि.: ${p.district}
            फोन: ${p.phone}, ई-मेल: ${p.email}
            एकूण विद्यार्थी: $stuCount (सक्रिय: $activeCount)
            आजची उपस्थिती (${MarathiDateUtils.formatIsoToDDMMYYYY(_attendanceDateIso.value)}): हजर ${todayAtt?.presentCount ?: _attendanceDraft.value.values.count { it == "P" }}, गैरहजर ${todayAtt?.absentCount ?: _attendanceDraft.value.values.count { it == "A" }}
            PM POSHAN चालू महिना (${MarathiDateUtils.MONTHS_MR[_poshanMonthZero.value]} ${_poshanYear.value}): शिजवलेले दिवस ${pSum.cookedDays}, एकूण ताट ${pSum.totalPlates}, शिल्लक तांदूळ ${String.format(Locale.US, "%.2f", pSum.remRice)} kg, शिल्लक अनुदान ₹${String.format(Locale.US, "%.2f", pSum.remFund)}
        """.trimIndent()
    }

    fun generateAiApplication(prompt: String, category: String, includeLiveContext: Boolean) {
        viewModelScope.launch {
            _aiLoading.value = true
            _aiApplicationDraft.value = ""
            val ctx = if (includeLiveContext) buildLiveSchoolContextForAi() else "शाळा: ${schoolProfile.value.schoolName}, UDISE: ${schoolProfile.value.udise}"
            try {
                aiRepository.generateMarathiApplicationStream(prompt, category, ctx).collect { partial ->
                    _aiApplicationDraft.value = partial
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast("AI अर्ज तयार करताना त्रुटी: ${e.localizedMessage}")
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun updateApplicationDraft(text: String) {
        _aiApplicationDraft.value = text
    }

    fun saveGeneratedApplication(title: String, recipient: String, subject: String, category: String, studentName: String) {
        val body = _aiApplicationDraft.value.trim()
        if (body.isBlank()) {
            showToast("कृपया प्रथम अर्ज तयार करा किंवा लिहा.")
            return
        }
        viewModelScope.launch {
            val app = SavedApplication(
                title = title.ifBlank { subject.ifBlank { category } },
                recipient = recipient,
                subject = subject.ifBlank { title },
                bodyText = body,
                category = category,
                relatedStudentName = studentName,
                issueDate = MarathiDateUtils.todayDDMMYYYY()
            )
            val res = repository.saveApplication(app)
            if (res.isSuccess) showToast("अर्ज क्लाउडवर सेव्ह झाला!")
        }
    }

    fun deleteSavedApplication(appId: String) {
        viewModelScope.launch {
            if (repository.deleteApplication(appId).isSuccess) showToast("अर्ज काढून टाकला.")
        }
    }

    fun designCustomReportWithAi(description: String, onDesigned: (CustomReportTemplate) -> Unit) {
        viewModelScope.launch {
            _aiLoading.value = true
            val res = aiRepository.designCustomReportWithAi(description)
            _aiLoading.value = false
            res.onSuccess { tpl ->
                showToast("AI ने नवीन अहवाल नमुना तयार केला! तपासून सेव्ह करा.")
                onDesigned(tpl)
            }.onFailure { err ->
                showToast("AI अहवाल डिझायनर त्रुटी: ${err.localizedMessage}")
            }
        }
    }

    // --- Notices & Dinvishesh ---
    fun saveNotice(notice: SchoolNotice) {
        viewModelScope.launch {
            if (repository.saveNotice(notice).isSuccess) showToast("सूचना सेव्ह झाली!")
        }
    }

    fun deleteNotice(noticeId: String) {
        viewModelScope.launch {
            if (repository.deleteNotice(noticeId).isSuccess) showToast("सूचना हटवली.")
        }
    }

    // --- Teachers (A Namuna / शिक्षक विभाग) ---
    fun saveTeacher(teacher: TeacherRecord) {
        viewModelScope.launch {
            val res = repository.saveTeacher(teacher)
            if (res.isSuccess) showToast("${teacher.fullName} यांची माहिती सेव्ह व सिंक झाली!")
            else showToast("शिक्षक माहिती सेव्ह करताना त्रुटी आली.")
        }
    }

    fun deleteTeacher(teacher: TeacherRecord) {
        viewModelScope.launch {
            val res = repository.deleteTeacher(teacher.id)
            if (res.isSuccess) showToast("${teacher.fullName} यांची नोंद हटवली.")
            else showToast("नोंद हटवताना त्रुटी आली.")
        }
    }

    suspend fun generateTeachersPdfFile(): File {
        val file = withContext(Dispatchers.IO) {
            RegisterExportEngine.generateTeachersANamunaPdf(appContext, schoolProfile.value, teachers.value)
        }
        refreshDownloadedPdfs()
        return file
    }

    fun exportTeachersExcelAndShare() {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                RegisterExportEngine.buildTeachersXlsx(appContext, schoolProfile.value, teachers.value)
            }
            FileExportHelper.saveFileToDownloads(appContext, file, file.name, RegisterExportEngine.XLSX_MIME)
            FileExportHelper.shareFile(appContext, file, RegisterExportEngine.XLSX_MIME, "शिक्षक अ नमुना Excel शेअर करा")
            showToast("शिक्षक अ नमुना Excel डाऊनलोड व शेअरसाठी तयार!")
        }
    }

    // --- Attendance Bhatta Registers (उपस्थिती भत्ता) ---
    fun saveBhattaRegister(register: BhattaRegister) {
        viewModelScope.launch {
            val res = repository.saveBhattaRegister(register)
            if (res.isSuccess) showToast("${register.accountHeadShort.ifBlank { register.title }} भत्ता रजिस्टर सेव्ह व सिंक झाले!")
            else showToast("भत्ता रजिस्टर सेव्ह करताना त्रुटी आली.")
        }
    }

    fun deleteBhattaRegister(register: BhattaRegister) {
        viewModelScope.launch {
            val res = repository.deleteBhattaRegister(register.id)
            if (res.isSuccess) showToast("भत्ता रजिस्टर हटवले.")
            else showToast("रजिस्टर हटवताना त्रुटी आली.")
        }
    }

    suspend fun generateBhattaPdfFile(registers: List<BhattaRegister>): File {
        val file = withContext(Dispatchers.IO) {
            RegisterExportEngine.generateBhattaRegisterPdf(appContext, schoolProfile.value, registers)
        }
        refreshDownloadedPdfs()
        return file
    }

    fun exportBhattaExcelAndShare(registers: List<BhattaRegister>) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                RegisterExportEngine.buildBhattaXlsx(appContext, schoolProfile.value, registers)
            }
            FileExportHelper.saveFileToDownloads(appContext, file, file.name, RegisterExportEngine.XLSX_MIME)
            FileExportHelper.shareFile(appContext, file, RegisterExportEngine.XLSX_MIME, "उपस्थिती भत्ता Excel शेअर करा")
            showToast("भत्ता रजिस्टर Excel डाऊनलोड व शेअरसाठी तयार!")
        }
    }

    // --- Jatvar & Minority Reports (जातवार व अल्पसंख्याक अहवाल) ---
    fun saveJatvarReport(report: JatvarReport) {
        viewModelScope.launch {
            val res = repository.saveJatvarReport(report)
            if (res.isSuccess) showToast("जातवार अहवाल (${report.academicYear}) सेव्ह व सिंक झाला!")
            else showToast("जातवार अहवाल सेव्ह करताना त्रुटी आली.")
        }
    }

    fun deleteJatvarReport(report: JatvarReport) {
        viewModelScope.launch {
            val res = repository.deleteJatvarReport(report.id)
            if (res.isSuccess) showToast("जातवार अहवाल हटवला.")
            else showToast("अहवाल हटवताना त्रुटी आली.")
        }
    }

    suspend fun generateJatvarPdfFile(report: JatvarReport): File {
        val file = withContext(Dispatchers.IO) {
            RegisterExportEngine.generateJatvarPdf(appContext, schoolProfile.value, report)
        }
        refreshDownloadedPdfs()
        return file
    }

    fun exportJatvarExcelAndShare(report: JatvarReport) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                RegisterExportEngine.buildJatvarXlsx(appContext, schoolProfile.value, report)
            }
            FileExportHelper.saveFileToDownloads(appContext, file, file.name, RegisterExportEngine.XLSX_MIME)
            FileExportHelper.shareFile(appContext, file, RegisterExportEngine.XLSX_MIME, "जातवार अहवाल Excel शेअर करा")
            showToast("जातवार अहवाल Excel डाऊनलोड व शेअरसाठी तयार!")
        }
    }

    // --- Full Backup & CSV Exports ---
    fun exportFullBackupJson(): File {
        val json = repository.buildFullBackupJson(
            profile = schoolProfile.value,
            students = students.value,
            attendance = attendanceMap.value,
            poshanMonths = poshanMonths.value,
            poshanConfig = poshanConfig.value,
            customReports = customReports.value,
            applications = applications.value,
            notices = notices.value,
            teachers = teachers.value,
            bhattaRegisters = bhattaRegisters.value,
            jatvarReports = jatvarReports.value
        )
        val fileName = "KanyaShala_Backup_${MarathiDateUtils.todayIsoDate()}.json"
        val file = FileExportHelper.writeTextToCacheFile(appContext, "backups", fileName, json)
        FileExportHelper.saveFileToDownloads(appContext, file, fileName, "application/json")
        showToast("पूर्ण बॅकअप फाईल डाऊनलोड झाली: $fileName")
        return file
    }

    fun restoreFromBackupUri(uri: Uri) {
        importFromFileUri(uri)
    }

    fun importFromFileUri(uri: Uri) {
        viewModelScope.launch {
            _importLoading.value = true
            try {
                val parsed = SheetAndBackupParser.parseUri(appContext, uri)
                processParsedTabularSheet(parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast("फाईल वाचताना त्रुटी: ${e.localizedMessage}")
            } finally {
                _importLoading.value = false
            }
        }
    }

    fun importFromSheetUrlOrText(rawUrlOrText: String) {
        if (rawUrlOrText.isBlank()) {
            showToast("कृपया Google Sheet लिंक किंवा डेटा पेस्ट करा.")
            return
        }
        viewModelScope.launch {
            _importLoading.value = true
            try {
                val parsed = SheetAndBackupParser.parseUrlOrPastedText(rawUrlOrText)
                processParsedTabularSheet(parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showToast(e.localizedMessage ?: "शीट आणताना त्रुटी आली.")
            } finally {
                _importLoading.value = false
            }
        }
    }

    private suspend fun processParsedTabularSheet(parsed: ParsedTabularSheet) {
        if (parsed.rawTextIfJson != null) {
            val res = repository.restoreFromBackupJson(
                jsonString = parsed.rawTextIfJson,
                currentProfile = schoolProfile.value,
                existingStudents = students.value
            )
            res.onSuccess { summary ->
                showToast(summary.toMarathiMessage())
            }.onFailure { err ->
                showToast("JSON बॅकअप त्रुटी: ${err.localizedMessage}")
            }
            return
        }

        var mapped = SheetAndBackupParser.mapSheetToImportResult(
            parsed = parsed,
            profile = schoolProfile.value,
            existingStudents = students.value
        )

        // If deterministic headers couldn't match student columns, ask Gemini AI to map them
        if (mapped.kind == DetectedImportKind.UNKNOWN_SHEET && parsed.headers.isNotEmpty() && parsed.rows.isNotEmpty()) {
            val aiMapRes = aiRepository.mapSheetHeadersWithAi(parsed.headers, parsed.rows)
            val aiMap = aiMapRes.getOrNull()
            if (!aiMap.isNullOrEmpty()) {
                mapped = SheetAndBackupParser.mapSheetToImportResult(
                    parsed = parsed,
                    profile = schoolProfile.value,
                    existingStudents = students.value,
                    aiFieldMap = aiMap
                )
            }
        }

        when (mapped.kind) {
            DetectedImportKind.STUDENT_SHEET -> {
                if (mapped.students.isEmpty()) {
                    showToast("शीटमध्ये विद्यार्थ्यांच्या वैध नोंदी सापडल्या नाहीत.")
                } else {
                    _stagedSheetImport.value = mapped
                    showToast("${mapped.sourceName} मधून ${mapped.students.size} विद्यार्थी ओळखले! तपासून सेव्ह करा.")
                }
            }
            DetectedImportKind.POSHAN_STOCK_SHEET -> {
                _stagedSheetImport.value = mapped
                showToast("पोषण आहार साठा शीटमधून ${mapped.poshanStock.size} वस्तू ओळखल्या!")
            }
            else -> {
                showToast("शीटमधील रकाने ओळखता आले नाहीत (${parsed.headers.take(4).joinToString(", ")}). कृपया नमुना शीट वापरा.")
            }
        }
    }

    fun clearStagedSheetImport() {
        _stagedSheetImport.value = null
    }

    fun confirmSaveStagedSheetImport(replaceExistingStudents: Boolean = false) {
        val staged = _stagedSheetImport.value ?: return
        viewModelScope.launch {
            _importLoading.value = true
            try {
                if (staged.kind == DetectedImportKind.POSHAN_STOCK_SHEET && staged.poshanStock.isNotEmpty()) {
                    val key = currentPoshanMonthKey()
                    val mData = ensurePoshanMonth(key)
                    val mergedStock = mData.stock.toMutableMap().apply {
                        putAll(staged.poshanStock)
                    }
                    val res = repository.savePoshanMonth(mData.copy(stock = mergedStock))
                    _stagedSheetImport.value = null
                    if (res.isSuccess) showToast("शीटमधून ${staged.poshanStock.size} पोषण आहार साठा नोंदी सेव्ह झाल्या!")
                    else showToast("साठा सेव्ह करताना त्रुटी आली.")
                } else if (staged.students.isNotEmpty()) {
                    if (replaceExistingStudents) {
                        students.value.forEach { oldStu ->
                            repository.deleteStudent(oldStu.id)
                        }
                    }
                    var savedCount = 0
                    staged.students.forEach { stu ->
                        if (repository.saveStudent(stu).isSuccess) savedCount++
                    }
                    _stagedSheetImport.value = null
                    showToast("शीटमधून $savedCount विद्यार्थ्यांची माहिती रजिस्टर व क्लाउडवर सेव्ह झाली!")
                }
            } finally {
                _importLoading.value = false
            }
        }
    }

    fun downloadSampleRegisterCsv() {
        val sampleStudents = if (students.value.isNotEmpty()) students.value.take(2) else com.example.model.DEFAULT_SEED_STUDENTS.take(2)
        val csv = FileExportHelper.buildStudentsCsv(sampleStudents)
        val name = "नमुना_जनरल_रजिस्टर_शीट.csv"
        val f = FileExportHelper.writeTextToCacheFile(appContext, "backups", name, csv)
        FileExportHelper.saveFileToDownloads(appContext, f, name, "text/csv")
        FileExportHelper.shareFile(appContext, f, "text/csv", "नमुना शीट डाऊनलोड / शेअर करा")
        showToast("नमुना शीट डाऊनलोड झाली: $name")
    }

    fun exportStudentsCsvAndShare() {
        val csv = FileExportHelper.buildStudentsCsv(students.value)
        val name = "General_Register_${MarathiDateUtils.todayIsoDate()}.csv"
        val f = FileExportHelper.writeTextToCacheFile(appContext, "backups", name, csv)
        FileExportHelper.saveFileToDownloads(appContext, f, name, "text/csv")
        FileExportHelper.shareFile(appContext, f, "text/csv", "रजिस्टर CSV शेअर करा")
        showToast("रजिस्टर CSV डाऊनलोड व शेअरसाठी तयार!")
    }

    fun exportPoshanCsvAndShare() {
        val key = currentPoshanMonthKey()
        val csv = FileExportHelper.buildPoshanCsv(key, ensurePoshanMonth(key), computeMonthSummary(key))
        val name = "PM_POSHAN_${key}.csv"
        val f = FileExportHelper.writeTextToCacheFile(appContext, "backups", name, csv)
        FileExportHelper.saveFileToDownloads(appContext, f, name, "text/csv")
        FileExportHelper.shareFile(appContext, f, "text/csv", "पोषण आहार CSV शेअर करा")
        showToast("पोषण आहार CSV डाऊनलोड व शेअरसाठी तयार!")
    }
}
