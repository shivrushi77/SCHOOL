package com.example.data

import android.content.Context
import com.example.R
import com.example.core.MarathiDateUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.BhattaEntryRow
import com.example.model.BhattaRegister
import com.example.model.CookInfo
import com.example.model.CustomReportColumn
import com.example.model.CustomReportTemplate
import com.example.model.DEFAULT_COOKS
import com.example.model.DEFAULT_NORMS_1_TO_5
import com.example.model.DEFAULT_NORMS_6_TO_8
import com.example.model.DEFAULT_RECIPES
import com.example.model.DEFAULT_SEED_BHATTA_REGISTERS
import com.example.model.DEFAULT_SEED_JATVAR_REPORTS
import com.example.model.DEFAULT_SEED_STUDENTS
import com.example.model.DEFAULT_SEED_TEACHERS
import com.example.model.DailyAttendance
import com.example.model.JatvarCasteRow
import com.example.model.JatvarMinorityRow
import com.example.model.JatvarReport
import com.example.model.PoshanConfig
import com.example.model.PoshanDayEntry
import com.example.model.PoshanMonthData
import com.example.model.PoshanRecipe
import com.example.model.PoshanStockEntry
import com.example.model.SavedApplication
import com.example.model.SchoolNotice
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.TeacherRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class SchoolRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("डेटा सिंक करण्यासाठी Google लॉगिन आवश्यक आहे.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    // --- 1. School Profile ---
    fun observeSchoolProfile(uid: String): Flow<SchoolProfile> = flow {
        val path = "users/$uid/profile/school"
        emitAll(
            userRoot(uid).collection("profile").document("school")
                .snapshots()
                .map { snap ->
                    snap.toObject(SchoolProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: SchoolProfile(userId = uid)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                }
        )
    }

    suspend fun saveSchoolProfile(profile: SchoolProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/profile/school"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("profile").document("school")
                .set(profile.toWriteMap(activeUid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 2. Students (General Register) ---
    fun observeStudents(uid: String): Flow<List<StudentRecord>> = flow {
        val path = "users/$uid/students"
        emitAll(
            userRoot(uid).collection("students")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.regNo.toIntOrNull() ?: 0 }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveStudent(student: StudentRecord): Result<String> {
        val uid = auth.currentUser?.uid
        val docId = student.id.ifBlank { "stu_${System.currentTimeMillis()}" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/${uid ?: "unauth"}/students/$docId"
        return try {
            val activeUid = requireUserId()
            val docRef = userRoot(activeUid).collection("students").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(student.toUpdateMap()).await()
            } else {
                docRef.set(student.toCreateMap(activeUid)).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialStudentsIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val col = userRoot(uid).collection("students")
            val existing = col.limit(1).get().await()
            if (existing.isEmpty) {
                DEFAULT_SEED_STUDENTS.forEach { stu ->
                    col.document(stu.id).set(stu.toCreateMap(uid)).await()
                }
            }
            val profileDoc = userRoot(uid).collection("profile").document("school").get().await()
            if (!profileDoc.exists()) {
                userRoot(uid).collection("profile").document("school")
                    .set(SchoolProfile(userId = uid).toWriteMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/seed")
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/students/$studentId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("students").document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 3. Daily Attendance ---
    fun observeAttendanceMap(uid: String): Flow<Map<String, DailyAttendance>> = flow {
        val path = "users/$uid/attendance"
        emitAll(
            userRoot(uid).collection("attendance")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyAttendance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.dateKey.ifBlank { it.id } }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveAttendance(attendance: DailyAttendance): Result<Unit> {
        val uid = auth.currentUser?.uid
        val safeKey = attendance.dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "-")
        val path = "users/${uid ?: "unauth"}/attendance/$safeKey"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("attendance").document(safeKey)
                .set(attendance.toWriteMap(activeUid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 4. PM POSHAN Months & Config ---
    fun observePoshanMonths(uid: String): Flow<Map<String, PoshanMonthData>> = flow {
        val path = "users/$uid/poshanMonths"
        emitAll(
            userRoot(uid).collection("poshanMonths")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PoshanMonthData::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.monthKey.ifBlank { it.id } }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun savePoshanMonth(monthData: PoshanMonthData): Result<Unit> {
        val uid = auth.currentUser?.uid
        val key = monthData.monthKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/${uid ?: "unauth"}/poshanMonths/$key"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("poshanMonths").document(key)
                .set(monthData.toWriteMap(activeUid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePoshanConfig(uid: String): Flow<PoshanConfig> = flow {
        val path = "users/$uid/poshanConfig/master"
        emitAll(
            userRoot(uid).collection("poshanConfig").document("master")
                .snapshots()
                .map { snap ->
                    val cfg = snap.toObject(PoshanConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (cfg == null || cfg.recipes.isEmpty()) PoshanConfig(userId = uid) else cfg
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                }
        )
    }

    suspend fun savePoshanConfig(config: PoshanConfig): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/poshanConfig/master"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("poshanConfig").document("master")
                .set(config.toWriteMap(activeUid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 5. Admin Custom Reports ---
    fun observeCustomReports(uid: String): Flow<List<CustomReportTemplate>> = flow {
        val path = "users/$uid/customReports"
        emitAll(
            userRoot(uid).collection("customReports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomReportTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveCustomReport(report: CustomReportTemplate): Result<String> {
        val uid = auth.currentUser?.uid
        val docId = report.id.ifBlank { "rep_${System.currentTimeMillis()}" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/${uid ?: "unauth"}/customReports/$docId"
        return try {
            val activeUid = requireUserId()
            val docRef = userRoot(activeUid).collection("customReports").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(report.toUpdateMap()).await()
            } else {
                docRef.set(report.toCreateMap(activeUid)).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomReport(reportId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/customReports/$reportId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("customReports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 6. AI Applications & Letters ---
    fun observeApplications(uid: String): Flow<List<SavedApplication>> = flow {
        val path = "users/$uid/applications"
        emitAll(
            userRoot(uid).collection("applications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveApplication(app: SavedApplication): Result<String> {
        val uid = auth.currentUser?.uid
        val docId = app.id.ifBlank { "app_${System.currentTimeMillis()}" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/${uid ?: "unauth"}/applications/$docId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("applications").document(docId)
                .set(app.toCreateMap(activeUid))
                .await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteApplication(appId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/applications/$appId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("applications").document(appId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 7. Notices & Dinvishesh ---
    fun observeNotices(uid: String): Flow<List<SchoolNotice>> = flow {
        val path = "users/$uid/notices"
        emitAll(
            userRoot(uid).collection("notices")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SchoolNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveNotice(notice: SchoolNotice): Result<String> {
        val uid = auth.currentUser?.uid
        val docId = notice.id.ifBlank { "not_${System.currentTimeMillis()}" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/${uid ?: "unauth"}/notices/$docId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("notices").document(docId)
                .set(notice.toCreateMap(activeUid))
                .await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/notices/$noticeId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 8. Teachers (A Namuna / शिक्षक विभाग) ---
    fun observeTeachers(uid: String): Flow<List<TeacherRecord>> = flow {
        val path = "users/$uid/teachers"
        emitAll(
            userRoot(uid).collection("teachers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeacherRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.serialNo.toIntOrNull() ?: 999 }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveTeacher(teacher: TeacherRecord): Result<String> {
        val uid = auth.currentUser?.uid
        val docId = teacher.id.ifBlank { "tch_${System.currentTimeMillis()}" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/${uid ?: "unauth"}/teachers/$docId"
        return try {
            val activeUid = requireUserId()
            val docRef = userRoot(activeUid).collection("teachers").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(teacher.toUpdateMap()).await()
            } else {
                docRef.set(teacher.toCreateMap(activeUid)).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeacher(teacherId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/teachers/$teacherId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("teachers").document(teacherId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialTeachersIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val col = userRoot(uid).collection("teachers")
            if (col.limit(1).get().await().isEmpty) {
                DEFAULT_SEED_TEACHERS.forEach { t ->
                    col.document(t.id).set(t.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/seed_teachers")
            Result.failure(e)
        }
    }

    // --- 9. Attendance Bhatta Registers (उपस्थिती भत्ता) ---
    fun observeBhattaRegisters(uid: String): Flow<List<BhattaRegister>> = flow {
        val path = "users/$uid/bhattaRegisters"
        emitAll(
            userRoot(uid).collection("bhattaRegisters")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BhattaRegister::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveBhattaRegister(register: BhattaRegister): Result<String> {
        val uid = auth.currentUser?.uid
        val docId = register.id.ifBlank { "bhatta_${System.currentTimeMillis()}" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/${uid ?: "unauth"}/bhattaRegisters/$docId"
        return try {
            val activeUid = requireUserId()
            val docRef = userRoot(activeUid).collection("bhattaRegisters").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(register.toUpdateMap()).await()
            } else {
                docRef.set(register.toCreateMap(activeUid)).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBhattaRegister(registerId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/bhattaRegisters/$registerId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("bhattaRegisters").document(registerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialBhattaIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val col = userRoot(uid).collection("bhattaRegisters")
            if (col.limit(1).get().await().isEmpty) {
                DEFAULT_SEED_BHATTA_REGISTERS.forEach { reg ->
                    col.document(reg.id).set(reg.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/seed_bhatta")
            Result.failure(e)
        }
    }

    // --- 10. Jatvar Caste & Minority Reports (जातवार अहवाल) ---
    fun observeJatvarReports(uid: String): Flow<List<JatvarReport>> = flow {
        val path = "users/$uid/jatvarReports"
        emitAll(
            userRoot(uid).collection("jatvarReports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(JatvarReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun saveJatvarReport(report: JatvarReport): Result<String> {
        val uid = auth.currentUser?.uid
        val docId = report.id.ifBlank { "jatvar_${System.currentTimeMillis()}" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/${uid ?: "unauth"}/jatvarReports/$docId"
        return try {
            val activeUid = requireUserId()
            val docRef = userRoot(activeUid).collection("jatvarReports").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(report.toUpdateMap()).await()
            } else {
                docRef.set(report.toCreateMap(activeUid)).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJatvarReport(reportId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/jatvarReports/$reportId"
        return try {
            val activeUid = requireUserId()
            userRoot(activeUid).collection("jatvarReports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialJatvarIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val col = userRoot(uid).collection("jatvarReports")
            if (col.limit(1).get().await().isEmpty) {
                DEFAULT_SEED_JATVAR_REPORTS.forEach { rep ->
                    col.document(rep.id).set(rep.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/seed_jatvar")
            Result.failure(e)
        }
    }

    // --- Full JSON Backup & Restore ---
    fun buildFullBackupJson(
        profile: SchoolProfile,
        students: List<StudentRecord>,
        attendance: Map<String, DailyAttendance>,
        poshanMonths: Map<String, PoshanMonthData>,
        poshanConfig: PoshanConfig,
        customReports: List<CustomReportTemplate>,
        applications: List<SavedApplication>,
        notices: List<SchoolNotice>,
        teachers: List<TeacherRecord> = emptyList(),
        bhattaRegisters: List<BhattaRegister> = emptyList(),
        jatvarReports: List<JatvarReport> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("app", "KanyaShalaSultanpur")
        root.put("exportedAt", MarathiDateUtils.todayDDMMYYYY())

        val profObj = JSONObject().apply {
            put("schoolName", profile.schoolName)
            put("taluka", profile.taluka)
            put("district", profile.district)
            put("kendra", profile.kendra)
            put("udise", profile.udise)
            put("phone", profile.phone)
            put("email", profile.email)
            put("pat1to5", profile.pat1to5)
            put("pat6to8", profile.pat6to8)
            put("rate1to5", profile.rate1to5)
            put("rate6to8", profile.rate6to8)
        }
        root.put("schoolProfile", profObj)

        val stuArr = JSONArray()
        students.forEach { s ->
            stuArr.put(JSONObject().apply {
                put("id", s.id)
                put("regNo", s.regNo)
                put("serialNo", s.serialNo)
                put("penId", s.penId)
                put("aadhaar", s.aadhaar)
                put("prefix", s.prefix)
                put("studentName", s.studentName)
                put("fatherName", s.fatherName)
                put("motherName", s.motherName)
                put("parentMobile", s.parentMobile)
                put("altMobile", s.altMobile)
                put("nationality", s.nationality)
                put("motherTongue", s.motherTongue)
                put("religion", s.religion)
                put("caste", s.caste)
                put("subCaste", s.subCaste)
                put("birthPlace", s.birthPlace)
                put("birthTaluka", s.birthTaluka)
                put("birthDistrict", s.birthDistrict)
                put("dobFormatted", s.dobFormatted)
                put("dobWords", s.dobWords)
                put("prevSchool", s.prevSchool)
                put("prevClass", s.prevClass)
                put("admDate", s.admDate)
                put("admClass", s.admClass)
                put("academicYear", s.academicYear)
                put("progress", s.progress)
                put("conduct", s.conduct)
                put("leaveDate", s.leaveDate)
                put("currentClass", s.currentClass)
                put("studyingSince", s.studyingSince)
                put("leaveReason", s.leaveReason)
                put("remark", s.remark)
                put("issueDate", s.issueDate)
                put("issuePlace", s.issuePlace)
            })
        }
        root.put("studentRecords", stuArr)

        val attObj = JSONObject()
        attendance.forEach { (dateKey, day) ->
            attObj.put(dateKey, JSONObject(day.records))
        }
        root.put("attendance", attObj)

        val pMonthsObj = JSONObject()
        poshanMonths.forEach { (mKey, mData) ->
            val mJson = JSONObject().apply {
                put("riceDate", mData.riceDate)
                put("grocDate", mData.grocDate)
                put("fundOp", mData.fundOp)
                put("fundRec", mData.fundRec)
                put("demandDays", mData.demandDays)
                put("stock", JSONObject().apply {
                    mData.stock.forEach { (k, v) ->
                        put(k, JSONObject().apply {
                            put("opening", v.opening)
                            put("received", v.received)
                        })
                    }
                })
                put("days", JSONObject().apply {
                    mData.days.forEach { (dKey, dVal) ->
                        put(dKey, JSONObject().apply {
                            put("day", dVal.day)
                            put("dow", dVal.dow)
                            put("type", dVal.type)
                            put("pat", dVal.pat)
                            put("beneficiaries", dVal.beneficiaries)
                            put("recipeId", dVal.recipeId)
                            put("savedFlag", dVal.savedFlag)
                        })
                    }
                })
            }
            pMonthsObj.put(mKey, mJson)
        }
        root.put("poshanMonths", pMonthsObj)

        val repArr = JSONArray()
        customReports.forEach { r ->
            repArr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("subtitle", r.subtitle)
                put("category", r.category)
                put("orientation", r.orientation)
                put("dataSource", r.dataSource)
                put("headerNote", r.headerNote)
                put("footerLeft", r.footerLeft)
                put("footerRight", r.footerRight)
                put("columns", JSONArray().apply {
                    r.columns.forEach { c ->
                        put(JSONObject().apply {
                            put("key", c.key)
                            put("label", c.label)
                            put("fieldType", c.fieldType)
                        })
                    }
                })
                put("rows", JSONArray().apply {
                    r.rows.forEach { row -> put(JSONObject(row)) }
                })
            })
        }
        root.put("customReports", repArr)

        val appArr = JSONArray()
        applications.forEach { a ->
            appArr.put(JSONObject().apply {
                put("title", a.title)
                put("recipient", a.recipient)
                put("subject", a.subject)
                put("bodyText", a.bodyText)
                put("category", a.category)
                put("relatedStudentName", a.relatedStudentName)
                put("issueDate", a.issueDate)
            })
        }
        root.put("applications", appArr)

        val notArr = JSONArray()
        notices.forEach { n ->
            notArr.put(JSONObject().apply {
                put("title", n.title)
                put("content", n.content)
                put("noticeDate", n.noticeDate)
                put("category", n.category)
            })
        }
        root.put("notices", notArr)

        val cfgObj = JSONObject().apply {
            put("weekPattern", poshanConfig.weekPattern)
            put("masterNorms1to5", JSONObject(poshanConfig.masterNorms1to5))
            put("masterNorms6to8", JSONObject(poshanConfig.masterNorms6to8))
            put("recipes", JSONArray().apply {
                poshanConfig.recipes.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("week", r.week)
                        put("dow", r.dow)
                        put("name", r.name)
                        put("mainPulses", JSONArray(r.mainPulses))
                        put("p1", JSONObject(r.p1))
                        put("p2", JSONObject(r.p2))
                    })
                }
            })
        }
        root.put("poshanConfig", cfgObj)

        val tchArr = JSONArray()
        teachers.forEach { t ->
            tchArr.put(JSONObject(t.toUpdateMap()).apply { put("id", t.id) })
        }
        root.put("teachers", tchArr)

        val bhattaArr = JSONArray()
        bhattaRegisters.forEach { b ->
            bhattaArr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("accountHead", b.accountHead)
                put("accountHeadShort", b.accountHeadShort)
                put("month1Label", b.month1Label)
                put("month2Label", b.month2Label)
                put("ratePerDay", b.ratePerDay)
                put("rows", JSONArray().apply { b.rows.forEach { put(JSONObject(it.toMap())) } })
            })
        }
        root.put("bhattaRegisters", bhattaArr)

        val jatvarArr = JSONArray()
        jatvarReports.forEach { j ->
            jatvarArr.put(JSONObject().apply {
                put("id", j.id)
                put("title", j.title)
                put("academicYear", j.academicYear)
                put("noteText", j.noteText)
                put("casteRows", JSONArray().apply { j.casteRows.forEach { put(JSONObject(it.toMap())) } })
                put("minorityRows", JSONArray().apply { j.minorityRows.forEach { put(JSONObject(it.toMap())) } })
            })
        }
        root.put("jatvarReports", jatvarArr)

        return root.toString(2)
    }

    data class RestoreSummary(
        val studentsCount: Int = 0,
        val attendanceDaysCount: Int = 0,
        val poshanMonthsCount: Int = 0,
        val reportsCount: Int = 0,
        val applicationsCount: Int = 0,
        val noticesCount: Int = 0,
        val teachersCount: Int = 0,
        val bhattaCount: Int = 0,
        val jatvarCount: Int = 0,
        val profileRestored: Boolean = false,
        val poshanConfigRestored: Boolean = false
    ) {
        val totalItems: Int
            get() = studentsCount + attendanceDaysCount + poshanMonthsCount +
                reportsCount + applicationsCount + noticesCount +
                teachersCount + bhattaCount + jatvarCount +
                (if (profileRestored) 1 else 0) + (if (poshanConfigRestored) 1 else 0)

        fun toMarathiMessage(): String {
            val parts = mutableListOf<String>()
            if (studentsCount > 0) parts.add("$studentsCount विद्यार्थी")
            if (teachersCount > 0) parts.add("$teachersCount शिक्षक")
            if (bhattaCount > 0) parts.add("$bhattaCount भत्ता रजिस्टर")
            if (jatvarCount > 0) parts.add("$jatvarCount जातवार अहवाल")
            if (attendanceDaysCount > 0) parts.add("$attendanceDaysCount दिवसांची हजेरी")
            if (poshanMonthsCount > 0) parts.add("$poshanMonthsCount पोषण महिने")
            if (poshanConfigRestored) parts.add("पोषण मेनू/नॉर्म्स")
            if (reportsCount > 0) parts.add("$reportsCount कस्टम अहवाल")
            if (applicationsCount > 0) parts.add("$applicationsCount अर्ज")
            if (noticesCount > 0) parts.add("$noticesCount सूचना")
            if (profileRestored) parts.add("शाळा माहिती")
            return if (parts.isEmpty()) "बॅकअपमधून कोणतीही नवीन नोंद आढळली नाही."
            else "बॅकअप रिस्टोअर यशस्वी! (${parts.joinToString(", ")}) क्लाउडवर सेव्ह झाले."
        }
    }

    suspend fun restoreFromBackupJson(
        jsonString: String,
        currentProfile: SchoolProfile = SchoolProfile(),
        existingStudents: List<StudentRecord> = emptyList()
    ): Result<RestoreSummary> {
        return try {
            val trimmed = jsonString.trim().trimStart('\uFEFF')
            val root = if (trimmed.startsWith("[")) {
                JSONObject().apply { put("studentRecords", JSONArray(trimmed)) }
            } else {
                JSONObject(trimmed)
            }

            var studentsCount = 0
            var attendanceDaysCount = 0
            var poshanMonthsCount = 0
            var reportsCount = 0
            var applicationsCount = 0
            var noticesCount = 0
            var teachersCount = 0
            var bhattaCount = 0
            var jatvarCount = 0
            var profileRestored = false
            var poshanConfigRestored = false

            // 1. Restore School Profile / HTML schoolSettings
            val profObj = root.optJSONObject("schoolProfile") ?: root.optJSONObject("schoolSettings")
            if (profObj != null) {
                val restoredProf = currentProfile.copy(
                    schoolName = profObj.optString("schoolName", currentProfile.schoolName).ifBlank { currentProfile.schoolName },
                    taluka = profObj.optString("taluka", currentProfile.taluka).ifBlank { currentProfile.taluka },
                    district = profObj.optString("district", currentProfile.district).ifBlank { currentProfile.district },
                    kendra = profObj.optString("kendra", currentProfile.kendra).ifBlank { currentProfile.kendra },
                    udise = profObj.optString("udise", currentProfile.udise).ifBlank { currentProfile.udise },
                    phone = profObj.optString("phone", currentProfile.phone),
                    email = profObj.optString("email", currentProfile.email),
                    pat1to5 = profObj.optInt("pat1to5", currentProfile.pat1to5),
                    pat6to8 = profObj.optInt("pat6to8", currentProfile.pat6to8),
                    rate1to5 = profObj.optDouble("rate1to5", currentProfile.rate1to5),
                    rate6to8 = profObj.optDouble("rate6to8", currentProfile.rate6to8)
                )
                if (saveSchoolProfile(restoredProf).isSuccess) {
                    profileRestored = true
                }
            }

            // 2. Restore Student Records (Android backup OR HTML Register backup OR raw arrays)
            val stuArr = root.optJSONArray("studentRecords")
                ?: root.optJSONArray("students")
                ?: root.optJSONArray("records")
                ?: root.optJSONArray("data")
            val existingByReg = existingStudents.associateBy { SheetAndBackupParser.normalizeDigits(it.regNo.trim()) }
            if (stuArr != null) {
                for (i in 0 until stuArr.length()) {
                    val o = stuArr.optJSONObject(i) ?: continue
                    val rawReg = SheetAndBackupParser.normalizeDigits(o.optString("regNo", "").trim())
                    val stuName = o.optString("studentName", "").ifBlank { o.optString("name", "") }.trim()
                    if (stuName.isBlank() && rawReg.isBlank()) continue

                    val regFinal = rawReg.ifBlank { (3099 + i).toString() }
                    val dobFmt = SheetAndBackupParser.normalizeDateString(o.optString("dobFormatted", ""))
                    val dobWords = o.optString("dobWords", "").ifBlank {
                        MarathiDateUtils.convertDDMMYYYYToMarathiWords(dobFmt)
                    }
                    val curCls = o.optString("currentClass", "१ ली").ifBlank { "१ ली" }

                    // HTML app stores photo as "photo": "data:image/jpeg;base64,...."
                    val rawPhoto = o.optString("photoBase64", "").ifBlank { o.optString("photo", "") }
                    val cleanPhoto = if (rawPhoto.contains("base64,")) rawPhoto.substringAfter("base64,") else rawPhoto

                    val matchedExisting = existingByReg[regFinal]
                    val rawId = o.optString("id", "").replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    val docId = matchedExisting?.id?.ifBlank { rawId }
                        ?: rawId.ifBlank { "rest_${regFinal.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}_$i" }

                    val rec = StudentRecord(
                        id = docId,
                        regNo = regFinal,
                        serialNo = o.optString("serialNo", (i + 1).toString().padStart(2, '0')),
                        penId = SheetAndBackupParser.normalizeDigits(o.optString("penId", "")).filter { it.isDigit() }.take(11),
                        aadhaar = SheetAndBackupParser.normalizeDigits(o.optString("aadhaar", "")).filter { it.isDigit() }.take(12),
                        prefix = o.optString("prefix", "कु.").ifBlank { "कु." },
                        studentName = stuName.ifBlank { "विद्यार्थी $regFinal" },
                        fatherName = o.optString("fatherName", ""),
                        motherName = o.optString("motherName", ""),
                        parentMobile = SheetAndBackupParser.normalizeDigits(o.optString("parentMobile", "")).filter { it.isDigit() }.takeLast(10),
                        altMobile = SheetAndBackupParser.normalizeDigits(o.optString("altMobile", "")).filter { it.isDigit() }.takeLast(10),
                        nationality = o.optString("nationality", "भारतीय").ifBlank { "भारतीय" },
                        motherTongue = o.optString("motherTongue", "मराठी").ifBlank { "मराठी" },
                        religion = o.optString("religion", "हिंदू").ifBlank { "हिंदू" },
                        caste = o.optString("caste", ""),
                        subCaste = o.optString("subCaste", ""),
                        birthPlace = o.optString("birthPlace", currentProfile.kendra),
                        birthTaluka = o.optString("birthTaluka", currentProfile.taluka),
                        birthDistrict = o.optString("birthDistrict", currentProfile.district),
                        dobFormatted = dobFmt,
                        dobWords = dobWords,
                        prevSchool = o.optString("prevSchool", ""),
                        prevClass = o.optString("prevClass", "अंगणवाडी"),
                        admDate = SheetAndBackupParser.normalizeDateString(o.optString("admDate", "")),
                        admClass = o.optString("admClass", "१ ली").ifBlank { "१ ली" },
                        academicYear = o.optString("academicYear", "२०२६-२०२७").ifBlank { "२०२६-२०२७" },
                        progress = o.optString("progress", "उत्तम").ifBlank { "उत्तम" },
                        conduct = o.optString("conduct", "चांगली").ifBlank { "चांगली" },
                        leaveDate = SheetAndBackupParser.normalizeDateString(o.optString("leaveDate", "")),
                        currentClass = curCls,
                        studyingSince = o.optString("studyingSince", "").ifBlank { "इयत्ता $curCls मध्ये जून २०२६ पासून" },
                        leaveReason = o.optString("leaveReason", "पुढील शिक्षणासाठी"),
                        remark = o.optString("remark", "सदर वर्गात शिकत आहे"),
                        issueDate = o.optString("issueDate", MarathiDateUtils.todayDDMMYYYY()),
                        issuePlace = o.optString("issuePlace", currentProfile.kendra),
                        photoBase64 = cleanPhoto.take(240000)
                    )
                    if (saveStudent(rec).isSuccess) {
                        studentsCount++
                    }
                }
            }

            // 3. Restore Attendance
            val attObj = root.optJSONObject("attendance")
            if (attObj != null) {
                attObj.keys().forEach { dateKey ->
                    val mapObj = attObj.optJSONObject(dateKey) ?: return@forEach
                    val recMap = mutableMapOf<String, String>()
                    var p = 0
                    var a = 0
                    mapObj.keys().forEach { sid ->
                        val v = mapObj.optString(sid, "P")
                        recMap[sid] = v
                        if (v == "A") a++ else p++
                    }
                    if (saveAttendance(DailyAttendance(dateKey = dateKey, records = recMap, presentCount = p, absentCount = a)).isSuccess) {
                        attendanceDaysCount++
                    }
                }
            }

            // 4. Restore PM POSHAN Months (Android `poshanMonths` OR HTML `months` where days is JSONArray with `saved`)
            val pMonthsObj = root.optJSONObject("poshanMonths") ?: root.optJSONObject("months")
            if (pMonthsObj != null) {
                pMonthsObj.keys().forEach { mKey ->
                    val mJson = pMonthsObj.optJSONObject(mKey) ?: return@forEach
                    val stockMap = mutableMapOf<String, PoshanStockEntry>()
                    mJson.optJSONObject("stock")?.let { stJson ->
                        stJson.keys().forEach { k ->
                            val item = stJson.optJSONObject(k)
                            if (item != null) {
                                stockMap[k] = PoshanStockEntry(
                                    opening = item.optDouble("opening", 0.0),
                                    received = item.optDouble("received", 0.0)
                                )
                            }
                        }
                    }

                    val daysMap = mutableMapOf<String, PoshanDayEntry>()
                    val dObj = mJson.optJSONObject("days")
                    val dArr = mJson.optJSONArray("days")
                    if (dObj != null) {
                        dObj.keys().forEach { k ->
                            val item = dObj.optJSONObject(k) ?: return@forEach
                            val saved = if (item.has("savedFlag")) item.optBoolean("savedFlag", false) else item.optBoolean("saved", false)
                            daysMap[k] = PoshanDayEntry(
                                day = item.optInt("day", k.toIntOrNull() ?: 1),
                                dow = item.optInt("dow", 1),
                                type = item.optString("type", "working"),
                                pat = item.optInt("pat", currentProfile.pat1to5),
                                beneficiaries = item.optInt("beneficiaries", 0),
                                recipeId = item.optString("recipeId", "w1d1"),
                                savedFlag = saved
                            )
                        }
                    } else if (dArr != null) {
                        for (j in 0 until dArr.length()) {
                            val item = dArr.optJSONObject(j) ?: continue
                            val dayNum = item.optInt("day", j + 1)
                            val saved = if (item.has("savedFlag")) item.optBoolean("savedFlag", false) else item.optBoolean("saved", false)
                            daysMap[dayNum.toString()] = PoshanDayEntry(
                                day = dayNum,
                                dow = item.optInt("dow", 1),
                                type = item.optString("type", "working"),
                                pat = item.optInt("pat", currentProfile.pat1to5),
                                beneficiaries = item.optInt("beneficiaries", 0),
                                recipeId = item.optString("recipeId", "w1d1"),
                                savedFlag = saved
                            )
                        }
                    }

                    if (savePoshanMonth(
                            PoshanMonthData(
                                id = mKey,
                                monthKey = mKey,
                                riceDate = mJson.optString("riceDate", ""),
                                grocDate = mJson.optString("grocDate", ""),
                                fundOp = mJson.optDouble("fundOp", 0.0),
                                fundRec = mJson.optDouble("fundRec", 0.0),
                                demandDays = mJson.optInt("demandDays", 20),
                                stock = stockMap,
                                days = daysMap
                            )
                        ).isSuccess
                    ) {
                        poshanMonthsCount++
                    }
                }
            }

            // 5. Restore PM POSHAN Config (`poshanConfig` OR HTML top-level `recipes` / `masterNorms` / `weekPattern`)
            val cfgRoot = root.optJSONObject("poshanConfig")
                ?: if (root.has("recipes") || root.has("masterNorms") || root.has("weekPattern")) root else null
            if (cfgRoot != null) {
                val weekPattern = cfgRoot.optString("weekPattern", "alt_13_24").ifBlank { "alt_13_24" }
                val mNormsObj = cfgRoot.optJSONObject("masterNorms")
                val norms15Json = cfgRoot.optJSONObject("masterNorms1to5") ?: mNormsObj?.optJSONObject("1to5")
                val norms68Json = cfgRoot.optJSONObject("masterNorms6to8") ?: mNormsObj?.optJSONObject("6to8")
                fun parseDoubleMap(obj: JSONObject?, fallback: Map<String, Double>): Map<String, Double> {
                    if (obj == null) return fallback
                    val m = mutableMapOf<String, Double>()
                    obj.keys().forEach { k -> m[k] = obj.optDouble(k, 0.0) }
                    return if (m.isEmpty()) fallback else m
                }
                val recArr = cfgRoot.optJSONArray("recipes")
                val recipesList = if (recArr != null && recArr.length() > 0) {
                    (0 until recArr.length()).mapNotNull { idx ->
                        val r = recArr.optJSONObject(idx) ?: return@mapNotNull null
                        val pulsesArr = r.optJSONArray("mainPulses")
                        val pulses = mutableListOf<String>()
                        if (pulsesArr != null) {
                            for (p in 0 until pulsesArr.length()) pulses.add(pulsesArr.optString(p))
                        }
                        PoshanRecipe(
                            id = r.optString("id", "w1d1"),
                            week = r.optInt("week", 1),
                            dow = r.optInt("dow", 1),
                            name = r.optString("name", ""),
                            mainPulses = pulses,
                            p1 = parseDoubleMap(r.optJSONObject("p1"), DEFAULT_NORMS_1_TO_5),
                            p2 = parseDoubleMap(r.optJSONObject("p2"), DEFAULT_NORMS_6_TO_8)
                        )
                    }
                } else DEFAULT_RECIPES

                if (savePoshanConfig(
                        PoshanConfig(
                            weekPattern = weekPattern,
                            masterNorms1to5 = parseDoubleMap(norms15Json, DEFAULT_NORMS_1_TO_5),
                            masterNorms6to8 = parseDoubleMap(norms68Json, DEFAULT_NORMS_6_TO_8),
                            recipes = recipesList
                        )
                    ).isSuccess
                ) {
                    poshanConfigRestored = true
                }
            }

            // 6. Restore Custom Reports
            val repArr = root.optJSONArray("customReports")
            if (repArr != null) {
                for (i in 0 until repArr.length()) {
                    val o = repArr.optJSONObject(i) ?: continue
                    val cols = mutableListOf<CustomReportColumn>()
                    o.optJSONArray("columns")?.let { ca ->
                        for (j in 0 until ca.length()) {
                            val co = ca.optJSONObject(j) ?: continue
                            cols.add(CustomReportColumn(co.optString("key"), co.optString("label"), co.optString("fieldType", "text")))
                        }
                    }
                    val rows = mutableListOf<Map<String, String>>()
                    o.optJSONArray("rows")?.let { ra ->
                        for (j in 0 until ra.length()) {
                            val ro = ra.optJSONObject(j) ?: continue
                            val rowMap = mutableMapOf<String, String>()
                            ro.keys().forEach { rk -> rowMap[rk] = ro.optString(rk, "") }
                            rows.add(rowMap)
                        }
                    }
                    if (saveCustomReport(
                            CustomReportTemplate(
                                id = o.optString("id", ""),
                                title = o.optString("title", "अहवाल"),
                                subtitle = o.optString("subtitle", ""),
                                category = o.optString("category", "सामान्य"),
                                orientation = o.optString("orientation", "portrait"),
                                dataSource = o.optString("dataSource", "custom"),
                                headerNote = o.optString("headerNote", ""),
                                footerLeft = o.optString("footerLeft", "वर्गशिक्षक स्वाक्षरी"),
                                footerRight = o.optString("footerRight", "मुख्याध्यापक स्वाक्षरी व शिक्का"),
                                columns = cols,
                                rows = rows
                            )
                        ).isSuccess
                    ) {
                        reportsCount++
                    }
                }
            }

            // 7. Restore Saved Applications
            val appArr = root.optJSONArray("applications")
            if (appArr != null) {
                for (i in 0 until appArr.length()) {
                    val o = appArr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "")
                    val bodyText = o.optString("bodyText", "")
                    if (title.isNotBlank() && bodyText.isNotBlank()) {
                        if (saveApplication(
                                SavedApplication(
                                    title = title,
                                    recipient = o.optString("recipient", ""),
                                    subject = o.optString("subject", title),
                                    bodyText = bodyText,
                                    category = o.optString("category", "अर्ज"),
                                    relatedStudentName = o.optString("relatedStudentName", ""),
                                    issueDate = o.optString("issueDate", MarathiDateUtils.todayDDMMYYYY())
                                )
                            ).isSuccess
                        ) {
                            applicationsCount++
                        }
                    }
                }
            }

            // 8. Restore Notices
            val notArr = root.optJSONArray("notices")
            if (notArr != null) {
                for (i in 0 until notArr.length()) {
                    val o = notArr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "")
                    val content = o.optString("content", "")
                    if (title.isNotBlank() && content.isNotBlank()) {
                        if (saveNotice(
                                SchoolNotice(
                                    title = title,
                                    content = content,
                                    noticeDate = o.optString("noticeDate", MarathiDateUtils.todayDDMMYYYY()),
                                    category = o.optString("category", "सूचना")
                                )
                            ).isSuccess
                        ) {
                            noticesCount++
                        }
                    }
                }
            }

            // 9. Restore Teachers
            val tchArr = root.optJSONArray("teachers")
            if (tchArr != null) {
                for (i in 0 until tchArr.length()) {
                    val o = tchArr.optJSONObject(i) ?: continue
                    val fullName = o.optString("fullName", "").trim()
                    if (fullName.isBlank()) continue
                    val rec = TeacherRecord(
                        id = o.optString("id", "tch_rest_$i").ifBlank { "tch_rest_$i" },
                        serialNo = o.optString("serialNo", (i + 1).toString()),
                        fullName = fullName,
                        designation = o.optString("designation", "सहाय्यक शिक्षक"),
                        currentPostJoinDate = o.optString("currentPostJoinDate", ""),
                        basicPay = o.optString("basicPay", "-"),
                        caste = o.optString("caste", ""),
                        dob = o.optString("dob", ""),
                        deptJoinDate = o.optString("deptJoinDate", ""),
                        psArrivalDate = o.optString("psArrivalDate", ""),
                        thisSchoolJoinDate = o.optString("thisSchoolJoinDate", ""),
                        prevSchoolPs = o.optString("prevSchoolPs", ""),
                        nativePlacePs = o.optString("nativePlacePs", ""),
                        distanceKm = o.optString("distanceKm", "-"),
                        eduQualification = o.optString("eduQualification", ""),
                        profQualification = o.optString("profQualification", ""),
                        msCit = o.optString("msCit", "होय"),
                        disabilityType = o.optString("disabilityType", "नाही"),
                        interDistrictTransferDate = o.optString("interDistrictTransferDate", "-"),
                        staysAtHq = o.optString("staysAtHq", "होय"),
                        currentClass = o.optString("currentClass", "-"),
                        lastYearClassResult = o.optString("lastYearClassResult", "-"),
                        signatureNote = o.optString("signatureNote", "")
                    )
                    if (saveTeacher(rec).isSuccess) teachersCount++
                }
            }

            // 10. Restore Bhatta Registers
            val bhattaArr = root.optJSONArray("bhattaRegisters")
            if (bhattaArr != null) {
                for (i in 0 until bhattaArr.length()) {
                    val o = bhattaArr.optJSONObject(i) ?: continue
                    val rows = mutableListOf<BhattaEntryRow>()
                    o.optJSONArray("rows")?.let { ra ->
                        for (j in 0 until ra.length()) {
                            val ro = ra.optJSONObject(j) ?: continue
                            rows.add(
                                BhattaEntryRow(
                                    id = ro.optString("id", "row_${i}_$j"),
                                    studentName = ro.optString("studentName", ""),
                                    studentClass = ro.optString("studentClass", "१ ला"),
                                    caste = ro.optString("caste", ""),
                                    month1Days = ro.optInt("month1Days", 0),
                                    month2Days = ro.optInt("month2Days", 0),
                                    parentSignature = ro.optString("parentSignature", "")
                                )
                            )
                        }
                    }
                    val reg = BhattaRegister(
                        id = o.optString("id", "bhatta_rest_$i").ifBlank { "bhatta_rest_$i" },
                        title = o.optString("title", "उपस्थिती भत्ता"),
                        accountHead = o.optString("accountHead", "VJNT"),
                        accountHeadShort = o.optString("accountHeadShort", "VJNT"),
                        month1Label = o.optString("month1Label", "महिना १ दिवस"),
                        month2Label = o.optString("month2Label", "महिना २ दिवस"),
                        ratePerDay = o.optDouble("ratePerDay", 1.0),
                        rows = rows
                    )
                    if (saveBhattaRegister(reg).isSuccess) bhattaCount++
                }
            }

            // 11. Restore Jatvar Reports
            val jatvarArr = root.optJSONArray("jatvarReports")
            if (jatvarArr != null) {
                for (i in 0 until jatvarArr.length()) {
                    val o = jatvarArr.optJSONObject(i) ?: continue
                    val casteRows = mutableListOf<JatvarCasteRow>()
                    o.optJSONArray("casteRows")?.let { ca ->
                        for (j in 0 until ca.length()) {
                            val co = ca.optJSONObject(j) ?: continue
                            casteRows.add(
                                JatvarCasteRow(
                                    className = co.optString("className", "१ ला"),
                                    scBoys = co.optInt("scBoys", 0), scGirls = co.optInt("scGirls", 0),
                                    stBoys = co.optInt("stBoys", 0), stGirls = co.optInt("stGirls", 0),
                                    ntBoys = co.optInt("ntBoys", 0), ntGirls = co.optInt("ntGirls", 0),
                                    vjBoys = co.optInt("vjBoys", 0), vjGirls = co.optInt("vjGirls", 0),
                                    obcBoys = co.optInt("obcBoys", 0), obcGirls = co.optInt("obcGirls", 0),
                                    openBoys = co.optInt("openBoys", 0), openGirls = co.optInt("openGirls", 0)
                                )
                            )
                        }
                    }
                    val minorityRows = mutableListOf<JatvarMinorityRow>()
                    o.optJSONArray("minorityRows")?.let { ma ->
                        for (j in 0 until ma.length()) {
                            val mo = ma.optJSONObject(j) ?: continue
                            minorityRows.add(
                                JatvarMinorityRow(
                                    className = mo.optString("className", "१ ला"),
                                    minorityBoys = mo.optInt("minorityBoys", 0),
                                    minorityGirls = mo.optInt("minorityGirls", 0),
                                    remark = mo.optString("remark", "")
                                )
                            )
                        }
                    }
                    val rep = JatvarReport(
                        id = o.optString("id", "jatvar_rest_$i").ifBlank { "jatvar_rest_$i" },
                        title = o.optString("title", "जातवार अहवाल"),
                        academicYear = o.optString("academicYear", "२०२६-२०२७"),
                        noteText = o.optString("noteText", ""),
                        casteRows = casteRows,
                        minorityRows = minorityRows
                    )
                    if (saveJatvarReport(rep).isSuccess) jatvarCount++
                }
            }

            Result.success(
                RestoreSummary(
                    studentsCount = studentsCount,
                    attendanceDaysCount = attendanceDaysCount,
                    poshanMonthsCount = poshanMonthsCount,
                    reportsCount = reportsCount,
                    applicationsCount = applicationsCount,
                    noticesCount = noticesCount,
                    teachersCount = teachersCount,
                    bhattaCount = bhattaCount,
                    jatvarCount = jatvarCount,
                    profileRestored = profileRestored,
                    poshanConfigRestored = poshanConfigRestored
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<T>.handleFlowError(
        error: Throwable,
        opType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, opType, path)
        }
        throw error
    }
}
