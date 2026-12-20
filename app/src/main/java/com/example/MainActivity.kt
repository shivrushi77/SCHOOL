package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AuthScreen
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.signOut
import com.example.data.AiAssistantRepository
import com.example.data.SchoolRepository
import com.example.ui.AiApplicationsScreen
import com.example.ui.AttendanceScreen
import com.example.ui.BackupAndSettingsScreen
import com.example.ui.BhattaScreen
import com.example.ui.CertificatePreviewScreen
import com.example.ui.DashboardScreen
import com.example.ui.DownloadsCenterScreen
import com.example.ui.JatvarScreen
import com.example.ui.NoticesInfoScreen
import com.example.ui.PoshanScreen
import com.example.ui.ReportsAndAdminScreen
import com.example.ui.SchoolBottomNavigationBar
import com.example.ui.SchoolManagementScreen
import com.example.ui.SheetImportPreviewDialog
import com.example.ui.TeachersScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.BottomTab
import com.example.viewmodel.SchoolViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        configureAppCheck(this, intent)
        super.onCreate(savedInstanceState)

        setContent {
            MyApplicationTheme {
                val authUser by remember { Firebase.auth.authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                if (authUser == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    val user = authUser!!
                    key(user.uid) {
                        AuthenticatedSchoolApp(
                            uid = user.uid,
                            userEmail = user.email.orEmpty()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedSchoolApp(
    uid: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: SchoolViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                SchoolViewModel(
                    repository = SchoolRepository(context),
                    aiRepository = AiAssistantRepository(),
                    currentUserId = uid,
                    appContext = context.applicationContext
                )
            }
        }
    )

    val currentScreen by vm.currentScreen.collectAsStateWithLifecycle()
    val activeBottomTab by vm.activeBottomTab.collectAsStateWithLifecycle()
    val userRole by vm.userRole.collectAsStateWithLifecycle()
    val profile by vm.schoolProfile.collectAsStateWithLifecycle()
    val students by vm.students.collectAsStateWithLifecycle()
    val attendanceMap by vm.attendanceMap.collectAsStateWithLifecycle()
    val attendanceDateIso by vm.attendanceDateIso.collectAsStateWithLifecycle()
    val attendanceDraft by vm.attendanceDraft.collectAsStateWithLifecycle()
    val absentTemplate by vm.absentTemplate.collectAsStateWithLifecycle()
    val editingStudent by vm.editingStudent.collectAsStateWithLifecycle()
    val previewStudentIds by vm.previewStudentIds.collectAsStateWithLifecycle()
    val previewCertType by vm.previewCertType.collectAsStateWithLifecycle()
    val ocrDraftStudents by vm.ocrDraftStudents.collectAsStateWithLifecycle()
    val aiLoading by vm.aiLoading.collectAsStateWithLifecycle()
    val aiDraft by vm.aiApplicationDraft.collectAsStateWithLifecycle()
    val poshanClassGroup by vm.poshanClassGroup.collectAsStateWithLifecycle()
    val poshanYear by vm.poshanYear.collectAsStateWithLifecycle()
    val poshanMonthZero by vm.poshanMonthZero.collectAsStateWithLifecycle()
    val poshanActiveDay by vm.poshanActiveDay.collectAsStateWithLifecycle()
    val poshanMonths by vm.poshanMonths.collectAsStateWithLifecycle()
    val poshanConfig by vm.poshanConfig.collectAsStateWithLifecycle()
    val customReports by vm.customReports.collectAsStateWithLifecycle()
    val activeCustomReport by vm.activeCustomReport.collectAsStateWithLifecycle()
    val applications by vm.applications.collectAsStateWithLifecycle()
    val notices by vm.notices.collectAsStateWithLifecycle()
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    val bhattaRegisters by vm.bhattaRegisters.collectAsStateWithLifecycle()
    val jatvarReports by vm.jatvarReports.collectAsStateWithLifecycle()
    val downloadedPdfs by vm.downloadedPdfs.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val syncError by vm.syncError.collectAsStateWithLifecycle()
    val importLoading by vm.importLoading.collectAsStateWithLifecycle()
    val stagedSheetImport by vm.stagedSheetImport.collectAsStateWithLifecycle()

    var schoolMgmtInitialSubTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val currentPoshanKey = "${poshanYear}_${poshanMonthZero}_$poshanClassGroup"
    val currentPoshanMonthData = remember(poshanMonths, currentPoshanKey, profile, poshanConfig) {
        vm.ensurePoshanMonth(currentPoshanKey)
    }
    val currentPoshanSummary = remember(currentPoshanMonthData, poshanConfig, profile) {
        vm.computeMonthSummary(currentPoshanKey)
    }

    val todayAttendancePresent = remember(attendanceMap, attendanceDateIso, students) {
        attendanceMap[attendanceDateIso]?.presentCount
            ?: students.count { it.leaveDate.isBlank() }
    }

    val showBottomBar = currentScreen == AppScreen.DASHBOARD ||
        currentScreen == AppScreen.NOTICES_INFO ||
        currentScreen == AppScreen.AI_APPLICATIONS ||
        currentScreen == AppScreen.BACKUP_SETTINGS

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                SchoolBottomNavigationBar(
                    selectedTab = activeBottomTab,
                    onSelectTab = { vm.selectBottomTab(it) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when {
                currentScreen == AppScreen.DASHBOARD && activeBottomTab == BottomTab.DOWNLOADS -> {
                    DownloadsCenterScreen(
                        pdfs = downloadedPdfs,
                        onRefresh = { vm.refreshDownloadedPdfs() },
                        onOpenPdf = { vm.openCachedPdfByName(it) },
                        onSaveToDownloads = { vm.downloadCachedPdfByName(it) },
                        onSharePdf = { vm.shareCachedPdfByName(it) },
                        onGoCertificates = {
                            vm.openCertificatePreview(listOfNotNull(students.firstOrNull()?.id), "lc")
                        },
                        onGoPoshanReports = { vm.navigateTo(AppScreen.POSHAN) },
                        onGoCustomReports = { vm.navigateTo(AppScreen.ADMIN_REPORTS) }
                    )
                }

                currentScreen == AppScreen.DASHBOARD -> {
                    DashboardScreen(
                        profile = profile,
                        userRole = userRole,
                        totalStudents = students.size,
                        todayPresent = todayAttendancePresent,
                        poshanSummary = currentPoshanSummary,
                        customReportsCount = customReports.size,
                        onSwitchRole = { vm.setRole(it) },
                        onVerifyAdminPin = { vm.verifyAdminPin(it) },
                        onNavigate = { target ->
                            schoolMgmtInitialSubTab = 0
                            vm.navigateTo(target)
                        },
                        onOpenQuickOcr = {
                            schoolMgmtInitialSubTab = 2
                            vm.clearEditingStudent()
                            vm.navigateTo(AppScreen.SCHOOL_MANAGEMENT)
                        },
                        onOpenQuickCertificate = {
                            val firstId = students.firstOrNull()?.id
                            if (firstId != null) {
                                vm.openCertificatePreview(listOf(firstId), "lc")
                            } else {
                                vm.navigateTo(AppScreen.SCHOOL_MANAGEMENT)
                            }
                        }
                    )
                }

                currentScreen == AppScreen.SCHOOL_MANAGEMENT -> {
                    SchoolManagementScreen(
                        profile = profile,
                        userRole = userRole,
                        students = students,
                        editingStudent = editingStudent,
                        ocrDraftStudents = ocrDraftStudents,
                        aiLoading = aiLoading,
                        importLoading = importLoading,
                        initialSubTab = schoolMgmtInitialSubTab,
                        onBack = {
                            vm.clearEditingStudent()
                            vm.navigateTo(AppScreen.DASHBOARD)
                        },
                        onStartNewStudent = { vm.startNewStudentForm() },
                        onEditStudent = { vm.startEditStudent(it) },
                        onClearEditing = { vm.clearEditingStudent() },
                        onSaveStudent = { rec, onSaved -> vm.saveStudent(rec, onSaved) },
                        onDeleteStudent = { vm.deleteStudent(it) },
                        onOpenCertificate = { ids, type -> vm.openCertificatePreview(ids, type) },
                        onAiFillStudent = { spoken, onDone -> vm.fillStudentFromVoiceOrText(spoken, onDone) },
                        onExtractPhotoOcr = { bmp -> vm.extractStudentsFromPhoto(bmp) },
                        onSaveAllOcrStudents = { vm.saveAllOcrStudents() },
                        onClearOcrDraft = { vm.clearOcrDraft() },
                        onImportSheetOrBackupUri = { uri -> vm.importFromFileUri(uri) },
                        onImportFromUrlOrText = { raw -> vm.importFromSheetUrlOrText(raw) },
                        onDownloadSampleSheet = { vm.downloadSampleRegisterCsv() },
                        onExportCsv = { vm.exportStudentsCsvAndShare() },
                        onOpenBhatta = { vm.navigateTo(AppScreen.BHATTA) },
                        onOpenJatvar = { vm.navigateTo(AppScreen.JATVAR) },
                        onShowToast = { vm.showToast(it) }
                    )
                }

                currentScreen == AppScreen.CERTIFICATE_PREVIEW -> {
                    CertificatePreviewScreen(
                        profile = profile,
                        userRole = userRole,
                        students = students,
                        selectedStudentIds = previewStudentIds,
                        initialCertType = previewCertType,
                        onBack = { vm.navigateTo(AppScreen.SCHOOL_MANAGEMENT) },
                        onEditStudent = { stu ->
                            vm.startEditStudent(stu)
                            schoolMgmtInitialSubTab = 1
                            vm.navigateTo(AppScreen.SCHOOL_MANAGEMENT)
                        },
                        onGeneratePdf = { type, list -> vm.generateCertificatePdfFile(type, list) },
                        onOpenPdf = { vm.openPdf(it) },
                        onDownloadPdf = { vm.downloadAndSavePdf(it) },
                        onSharePdf = { vm.sharePdf(it) }
                    )
                }

                currentScreen == AppScreen.POSHAN -> {
                    PoshanScreen(
                        profile = profile,
                        userRole = userRole,
                        classGroup = poshanClassGroup,
                        year = poshanYear,
                        monthZero = poshanMonthZero,
                        activeDay = poshanActiveDay,
                        monthData = currentPoshanMonthData,
                        summary = currentPoshanSummary,
                        config = poshanConfig,
                        aiLoading = aiLoading,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onContextChange = { cg, y, m -> vm.setPoshanContext(cg, y, m) },
                        onDaySelect = { vm.setPoshanActiveDay(it) },
                        onSaveDay = { vm.savePoshanDay(it) },
                        onDeleteDay = { vm.deletePoshanDay(it) },
                        onAddSunday = { vm.addCurrentSundayIfNeeded() },
                        onPullAttendanceForDay = { vm.pullTodayAttendanceIntoActivePoshanDay() },
                        onSaveStock = { vm.savePoshanStock(it) },
                        onCarryForwardPrev = { vm.carryForwardFromPrevMonth() },
                        onCarryForwardNext = { vm.carryForwardToNextMonth() },
                        onSaveConfig = { cfg, apply -> vm.savePoshanConfig(cfg, apply) },
                        onApplyShortcutMaster = { norms, cg -> vm.applyShortcutMasterToRecipes(norms, cg) },
                        onResetRecipes = { vm.resetPoshanRecipesToDefault() },
                        onCalcDayUsage = { d, cg -> vm.calcDayUsage(d, cg) },
                        onAiFillPoshan = { txt, cb -> vm.fillPoshanFromVoiceOrText(txt, cb) },
                        onGeneratePoshanPdf = { rType, orient -> vm.generatePoshanPdfFile(rType, orient) },
                        onOpenPdf = { vm.openPdf(it) },
                        onDownloadPdf = { vm.downloadAndSavePdf(it) },
                        onSharePdf = { vm.sharePdf(it) },
                        onExportCsv = { vm.exportPoshanCsvAndShare() },
                        onShowToast = { vm.showToast(it) }
                    )
                }

                currentScreen == AppScreen.ATTENDANCE -> {
                    AttendanceScreen(
                        profile = profile,
                        userRole = userRole,
                        students = students,
                        attendanceDateIso = attendanceDateIso,
                        attendanceDraft = attendanceDraft,
                        absentTemplate = absentTemplate,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onDateChange = { vm.setAttendanceDate(it) },
                        onToggleAttendance = { sid, st -> vm.toggleStudentAttendance(sid, st) },
                        onMarkAllPresent = { ids -> vm.markAllPresent(ids) },
                        onSaveAttendance = { syncPoshan -> vm.saveAttendanceToCloud(syncPoshan) },
                        onSyncToPoshan = { vm.syncSelectedDateAttendanceToPoshan() },
                        onUpdateAbsentTemplate = { vm.updateAbsentTemplate(it) },
                        onFormatAbsentMessage = { stu -> vm.formatAbsentMessage(stu) },
                        onShowToast = { vm.showToast(it) }
                    )
                }

                currentScreen == AppScreen.TEACHER_DEPT -> {
                    TeachersScreen(
                        profile = profile,
                        userRole = userRole,
                        teachers = teachers,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onSaveTeacher = { vm.saveTeacher(it) },
                        onDeleteTeacher = { vm.deleteTeacher(it) },
                        onGeneratePdf = { vm.generateTeachersPdfFile() },
                        onOpenPdf = { vm.openPdf(it) },
                        onDownloadPdf = { vm.downloadAndSavePdf(it) },
                        onSharePdf = { vm.sharePdf(it) },
                        onDownloadAndShareExcel = { vm.exportTeachersExcelAndShare() },
                        onShowToast = { vm.showToast(it) }
                    )
                }

                currentScreen == AppScreen.BHATTA -> {
                    BhattaScreen(
                        profile = profile,
                        userRole = userRole,
                        registers = bhattaRegisters,
                        students = students,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onSaveRegister = { vm.saveBhattaRegister(it) },
                        onDeleteRegister = { vm.deleteBhattaRegister(it) },
                        onGeneratePdf = { regs -> vm.generateBhattaPdfFile(regs) },
                        onOpenPdf = { vm.openPdf(it) },
                        onDownloadPdf = { vm.downloadAndSavePdf(it) },
                        onSharePdf = { vm.sharePdf(it) },
                        onDownloadAndShareExcel = { regs -> vm.exportBhattaExcelAndShare(regs) },
                        onShowToast = { vm.showToast(it) }
                    )
                }

                currentScreen == AppScreen.JATVAR -> {
                    JatvarScreen(
                        profile = profile,
                        userRole = userRole,
                        reports = jatvarReports,
                        students = students,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onSaveReport = { vm.saveJatvarReport(it) },
                        onDeleteReport = { vm.deleteJatvarReport(it) },
                        onGeneratePdf = { rep -> vm.generateJatvarPdfFile(rep) },
                        onOpenPdf = { vm.openPdf(it) },
                        onDownloadPdf = { vm.downloadAndSavePdf(it) },
                        onSharePdf = { vm.sharePdf(it) },
                        onDownloadAndShareExcel = { rep -> vm.exportJatvarExcelAndShare(rep) },
                        onShowToast = { vm.showToast(it) }
                    )
                }

                currentScreen == AppScreen.AI_APPLICATIONS -> {
                    AiApplicationsScreen(
                        profile = profile,
                        userRole = userRole,
                        students = students,
                        savedApplications = applications,
                        aiDraft = aiDraft,
                        aiLoading = aiLoading,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onGenerateAiApp = { prompt, cat, includeCtx -> vm.generateAiApplication(prompt, cat, includeCtx) },
                        onUpdateDraft = { vm.updateApplicationDraft(it) },
                        onSaveApplication = { t, r, s, c, st -> vm.saveGeneratedApplication(t, r, s, c, st) },
                        onDeleteApplication = { vm.deleteSavedApplication(it) },
                        onGenerateAppPdf = { app -> vm.generateApplicationPdfFile(app) },
                        onOpenPdf = { vm.openPdf(it) },
                        onDownloadPdf = { vm.downloadAndSavePdf(it) },
                        onSharePdf = { vm.sharePdf(it) },
                        onShowToast = { vm.showToast(it) }
                    )
                }

                currentScreen == AppScreen.ADMIN_REPORTS -> {
                    ReportsAndAdminScreen(
                        profile = profile,
                        userRole = userRole,
                        customReports = customReports,
                        activeTemplate = activeCustomReport,
                        aiLoading = aiLoading,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onVerifyAdminPin = { vm.verifyAdminPin(it) },
                        onSetActiveTemplate = { vm.setActiveCustomReport(it) },
                        onSaveReport = { vm.saveCustomReport(it) },
                        onDeleteReport = { vm.deleteCustomReport(it) },
                        onResolveRows = { vm.resolveCustomReportRows(it) },
                        onAiDesignReport = { desc, cb -> vm.designCustomReportWithAi(desc, cb) },
                        onGenerateReportPdf = { tpl -> vm.generateCustomReportPdfFile(tpl) },
                        onOpenPdf = { vm.openPdf(it) },
                        onDownloadPdf = { vm.downloadAndSavePdf(it) },
                        onSharePdf = { vm.sharePdf(it) },
                        onShowToast = { vm.showToast(it) }
                    )
                }

                currentScreen == AppScreen.BACKUP_SETTINGS -> {
                    BackupAndSettingsScreen(
                        profile = profile,
                        userEmail = userEmail,
                        userRole = userRole,
                        syncError = syncError,
                        importLoading = importLoading,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onSaveProfile = { vm.saveSchoolProfile(it) },
                        onExportFullBackup = { vm.exportFullBackupJson() },
                        onRestoreBackupUri = { uri -> vm.restoreFromBackupUri(uri) },
                        onImportFromUrlOrText = { raw -> vm.importFromSheetUrlOrText(raw) },
                        onDownloadSampleSheet = { vm.downloadSampleRegisterCsv() },
                        onExportStudentsCsv = { vm.exportStudentsCsvAndShare() },
                        onExportPoshanCsv = { vm.exportPoshanCsvAndShare() },
                        onSignOut = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope
                            )
                        }
                    )
                }

                currentScreen == AppScreen.NOTICES_INFO -> {
                    NoticesInfoScreen(
                        profile = profile,
                        userRole = userRole,
                        notices = notices,
                        onBack = { vm.navigateTo(AppScreen.DASHBOARD) },
                        onSaveNotice = { vm.saveNotice(it) },
                        onDeleteNotice = { vm.deleteNotice(it) }
                    )
                }
            }

            val stagedImport = stagedSheetImport
            if (stagedImport != null) {
                SheetImportPreviewDialog(
                    staged = stagedImport,
                    isLoading = importLoading,
                    onConfirm = { replaceExisting -> vm.confirmSaveStagedSheetImport(replaceExisting) },
                    onDismiss = { vm.clearStagedSheetImport() }
                )
            }
        }
    }
}
