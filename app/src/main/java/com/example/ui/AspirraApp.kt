package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.exam.ExamViewModel
import com.example.ui.motion.AspirraMotion
import com.example.ui.screens.dashboard.OverviewScreen
import com.example.ui.screens.exam.AdminContentScreen
import com.example.ui.screens.exam.CbtExamScreen
import com.example.ui.screens.exam.ExamResultReviewScreen
import com.example.ui.screens.exam.ImprovementCentreScreen
import com.example.ui.screens.exam.PyqLibraryScreen
import com.example.ui.screens.exam.TestCentreScreen
import com.example.ui.screens.focus.FocusStudioScreen
import com.example.ui.screens.habits.HabitsGoalsScreen
import com.example.ui.screens.more.MoreHubScreen
import com.example.ui.screens.more.NotificationsScreen
import com.example.ui.screens.more.ReportsScreen
import com.example.ui.screens.more.SettingsScreen
import com.example.ui.screens.publicscreens.ForgotPasswordScreen
import com.example.ui.screens.publicscreens.LoginScreen
import com.example.ui.screens.publicscreens.OnboardingScreen
import com.example.ui.screens.publicscreens.PublicInfoScreen
import com.example.ui.screens.publicscreens.RegisterScreen
import com.example.ui.screens.publicscreens.WelcomeScreen
import com.example.ui.screens.relief.ReliefSpaceScreen
import com.example.ui.screens.study.ErrorNotebookScreen
import com.example.ui.screens.study.NotesResourcesScreen
import com.example.ui.screens.study.RevisionEngineScreen
import com.example.ui.screens.study.StudyHubScreen
import com.example.ui.screens.study.SyllabusScreen
import com.example.ui.screens.tests.TestsAnalyticsScreen
import com.example.ui.theme.AspirraTheme
import com.example.ui.theme.AspirraThemeTokens

private enum class MainTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
) {
    OVERVIEW("overview", "Overview", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    STUDY("study", "Study", Icons.Rounded.EventNote, Icons.Outlined.EventNote),
    TESTS("tests", "Tests", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph),
    FOCUS("focus", "Focus", Icons.Rounded.Timer, Icons.Outlined.Timer),
    MORE("more", "More", Icons.Rounded.GridView, Icons.Outlined.GridView),
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@Composable
fun AspirraApp(
    vm: AspirraViewModel = viewModel(),
    examVm: ExamViewModel = viewModel(),
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val examTargets by vm.examTargets.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val syllabus by vm.syllabus.collectAsStateWithLifecycle()
    val revisions by vm.revisions.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()
    val resources by vm.resources.collectAsStateWithLifecycle()
    val tests by vm.tests.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val habitCompletions by vm.habitCompletions.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val moods by vm.moods.collectAsStateWithLifecycle()
    val journals by vm.journals.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val pendingSyncCount by vm.pendingSyncCount.collectAsStateWithLifecycle()
    val syncState by vm.syncState.collectAsStateWithLifecycle()
    val authState by vm.authState.collectAsStateWithLifecycle()
    val focusState by vm.focusState.collectAsStateWithLifecycle()
    val exportedJson by vm.exportedJson.collectAsStateWithLifecycle()

    LaunchedEffect(prefs.activeUserId) {
        examVm.bindUserId(prefs.activeUserId)
    }
    val examSyllabusVersions by examVm.syllabusVersions.collectAsStateWithLifecycle()
    val examSyllabusChapters by examVm.syllabusChapters.collectAsStateWithLifecycle()
    val examBlueprints by examVm.blueprints.collectAsStateWithLifecycle()
    val examQuestions by examVm.allQuestions.collectAsStateWithLifecycle()
    val pyqSources by examVm.pyqSources.collectAsStateWithLifecycle()
    val examAuditLogs by examVm.auditLogs.collectAsStateWithLifecycle()
    val examVerifiedAnswerIds by examVm.verifiedAnswerIds.collectAsStateWithLifecycle()
    val practiceRevealedAnswers by examVm.practiceRevealedAnswers.collectAsStateWithLifecycle()
    val activeExamSessions by examVm.activeSessions.collectAsStateWithLifecycle()
    val allExamSessions by examVm.allSessions.collectAsStateWithLifecycle()
    val examResults by examVm.examResults.collectAsStateWithLifecycle()
    val cbtState by examVm.cbtState.collectAsStateWithLifecycle()
    val reviewState by examVm.reviewState.collectAsStateWithLifecycle()
    val examMessage by examVm.message.collectAsStateWithLifecycle()

    // Lightweight overlay / sub-route stack cleanly supporting BackHandler
    var publicSubRoute by remember { mutableStateOf<String?>(null) } // "login", "register", "forgot", "public:<key>"
    var appSubRoute by remember { mutableStateOf<String?>(null) } // "syllabus", ..., "exam_centre", "exam_cbt", "exam_result", "exam_improvement", "exam_pyq", "exam_admin"
    val tabHistory = remember { mutableStateListOf(MainTab.OVERVIEW) }
    val activeTab = tabHistory.lastOrNull() ?: MainTab.OVERVIEW

    val unreadNotifications = remember(notifications) { notifications.count { !it.isRead } }

    AspirraTheme(
        themePreference = prefs.themePreference,
        reducedMotion = prefs.reducedMotion,
    ) {
        val hasSession = prefs.activeUserId.isNotBlank()

        if (!hasSession) {
            BackHandler(enabled = publicSubRoute != null) {
                vm.clearAuthMessages()
                publicSubRoute = null
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                AnimatedContent(
                    targetState = publicSubRoute ?: "welcome",
                    transitionSpec = {
                        (fadeIn(tween(AspirraMotion.ScreenDuration, easing = AspirraMotion.EmphasizedDecelerate)) +
                            slideInHorizontally(tween(AspirraMotion.ScreenDuration)) { it / 12 }) togetherWith
                            (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 16 })
                    },
                    label = "publicNav",
                ) { route ->
                    when {
                        route == "welcome" -> WelcomeScreen(
                            isSupabaseConfigured = vm.isSupabaseConfigured,
                            onSignInClick = { vm.clearAuthMessages(); publicSubRoute = "login" },
                            onRegisterClick = { vm.clearAuthMessages(); publicSubRoute = "register" },
                            onContinueOffline = { vm.enterOfflineWorkspace { publicSubRoute = null } },
                            onOpenPublicPage = { publicSubRoute = "public:$it" },
                        )
                        route == "login" -> LoginScreen(
                            authState = authState,
                            onBack = { vm.clearAuthMessages(); publicSubRoute = null },
                            onSignIn = { e, p -> vm.signIn(e, p) { publicSubRoute = null } },
                            onGoRegister = { vm.clearAuthMessages(); publicSubRoute = "register" },
                            onGoForgot = { vm.clearAuthMessages(); publicSubRoute = "forgot" },
                            onContinueOffline = { vm.enterOfflineWorkspace { publicSubRoute = null } },
                        )
                        route == "register" -> RegisterScreen(
                            authState = authState,
                            onBack = { vm.clearAuthMessages(); publicSubRoute = null },
                            onRegister = { n, e, p, c -> vm.register(n, e, p, c) { publicSubRoute = null } },
                            onGoLogin = { vm.clearAuthMessages(); publicSubRoute = "login" },
                            onOpenPrivacy = { publicSubRoute = "public:privacy" },
                        )
                        route == "forgot" -> ForgotPasswordScreen(
                            authState = authState,
                            onBack = { vm.clearAuthMessages(); publicSubRoute = "login" },
                            onRecover = vm::recoverPassword,
                        )
                        route.startsWith("public:") -> PublicInfoScreen(
                            pageKey = route.removePrefix("public:"),
                            onBack = { publicSubRoute = null },
                            onSubmitSupport = vm::submitFeedback,
                        )
                    }
                }
            }
        } else if (!prefs.onboardingComplete && profile?.onboardingCompleted != true) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                OnboardingScreen(
                    initialName = profile?.displayName.orEmpty(),
                    onComplete = { name, cls, exam, year, mode, inst, targets ->
                        vm.completeOnboarding(name, cls, exam, year, mode, inst, targets) {
                            tabHistory.clear()
                            tabHistory.add(MainTab.OVERVIEW)
                        }
                    },
                )
            }
        } else {
            // Back handler for secondary screens & tab stack
            BackHandler(enabled = appSubRoute != null || tabHistory.size > 1) {
                if (appSubRoute != null) {
                    appSubRoute = null
                } else if (tabHistory.size > 1) {
                    tabHistory.removeAt(tabHistory.lastIndex)
                }
            }

            fun navigateTab(tab: MainTab) {
                appSubRoute = null
                if (tab != activeTab) {
                    tabHistory.remove(tab)
                    tabHistory.add(tab)
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                val useRail = maxWidth >= 600.dp

                val currentSub = appSubRoute
                if (currentSub != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        AnimatedContent(
                            targetState = currentSub,
                            transitionSpec = {
                                (fadeIn(tween(240, easing = AspirraMotion.EmphasizedDecelerate)) +
                                    slideInHorizontally(AspirraMotion.ScreenSpring) { it / 12 } +
                                    scaleIn(tween(260), initialScale = 0.96f)) togetherWith
                                    (fadeOut(tween(180)) +
                                        slideOutHorizontally(tween(200)) { -it / 16 } +
                                        scaleOut(tween(200), targetScale = 0.97f))
                            },
                            label = "subScreen",
                        ) { sub ->
                            when {
                                sub == "syllabus" -> SyllabusScreen(
                                    chapters = syllabus,
                                    onBack = { appSubRoute = null },
                                    onUpdateTopics = vm::updateChapterTopics,
                                    onToggleRevision = vm::toggleChapterRevisionFlag,
                                )
                                sub == "revisions" -> RevisionEngineScreen(
                                    revisions = revisions,
                                    onBack = { appSubRoute = null },
                                    onAdd = vm::addRevision,
                                    onToggle = vm::toggleRevisionCompleted,
                                    onDelete = vm::deleteRevision,
                                )
                                sub == "errors" -> ErrorNotebookScreen(
                                    errors = errors,
                                    onBack = { appSubRoute = null },
                                    onSaveError = { existing, subj, chap, topic, cat, qRef, mistake, sol, sugg, status ->
                                        vm.saveError(
                                            existing = existing,
                                            subject = subj,
                                            chapterName = chap,
                                            topicName = topic,
                                            category = cat,
                                            questionRef = qRef,
                                            studentMistake = mistake,
                                            correctSolution = sol,
                                            revisionSuggestion = sugg,
                                            revisionStatus = status,
                                        )
                                    },
                                    onSetStatus = vm::setErrorRevisionStatus,
                                    onRepeat = vm::incrementErrorRepeat,
                                    onDelete = vm::deleteError,
                                )
                                sub == "resources" -> NotesResourcesScreen(
                                    resources = resources,
                                    onBack = { appSubRoute = null },
                                    onSave = vm::saveResource,
                                    onDelete = vm::deleteResource,
                                )
                                sub == "habits" -> HabitsGoalsScreen(
                                    habits = habits,
                                    completions = habitCompletions,
                                    goals = goals,
                                    onBack = { appSubRoute = null },
                                    onAddHabit = vm::addHabit,
                                    onToggleHabit = vm::toggleHabitToday,
                                    onDeleteHabit = vm::deleteHabit,
                                    onAddGoal = vm::addGoal,
                                    onStepGoal = vm::stepGoalProgress,
                                    onDeleteGoal = vm::deleteGoal,
                                )
                                sub == "relief" -> ReliefSpaceScreen(
                                    moods = moods,
                                    journals = journals,
                                    onBack = { appSubRoute = null },
                                    onLogMood = vm::logMood,
                                    onSaveJournal = vm::saveJournal,
                                    onDeleteJournal = vm::deleteJournal,
                                )
                                sub == "reports" -> ReportsScreen(
                                    tasks = tasks,
                                    sessions = sessions,
                                    syllabus = syllabus,
                                    revisions = revisions,
                                    tests = tests,
                                    onBack = { appSubRoute = null },
                                )
                                sub == "notifications" -> NotificationsScreen(
                                    prefs = prefs,
                                    items = notifications,
                                    onBack = { appSubRoute = null },
                                    onUpdatePrefs = vm::updateReminderPrefs,
                                    onMarkAllRead = vm::markAllNotificationsRead,
                                )
                                sub == "settings" -> SettingsScreen(
                                    prefs = prefs,
                                    profile = profile,
                                    syncState = syncState,
                                    pendingSyncCount = pendingSyncCount,
                                    isSupabaseConfigured = vm.isSupabaseConfigured,
                                    exportedJson = exportedJson,
                                    onBack = { appSubRoute = null },
                                    onSetTheme = vm::setTheme,
                                    onSetReducedMotion = vm::setReducedMotion,
                                    onUpdateProfile = vm::updateProfile,
                                    onSyncNow = vm::triggerSyncNow,
                                    onExportData = vm::exportData,
                                    onClearExport = vm::clearExportedJson,
                                    onSignOut = { vm.signOut { appSubRoute = null; publicSubRoute = null } },
                                    onDeleteAccount = { vm.deleteAccountAndData { appSubRoute = null; publicSubRoute = null } },
                                )
                                sub == "exam_centre" -> TestCentreScreen(
                                    syllabusVersions = examSyllabusVersions,
                                    chapters = examSyllabusChapters,
                                    questions = examQuestions,
                                    activeSessions = activeExamSessions,
                                    results = examResults,
                                    statusMessage = examMessage,
                                    onDismissMessage = examVm::clearMessage,
                                    onBack = { appSubRoute = null },
                                    onStartExam = { req ->
                                        examVm.startNewExam(req) { appSubRoute = "exam_cbt" }
                                    },
                                    onResumeSession = { sid ->
                                        examVm.openSession(sid) { appSubRoute = "exam_cbt" }
                                    },
                                    onOpenResult = { sid ->
                                        examVm.openReview(sid)
                                        appSubRoute = "exam_result"
                                    },
                                    onOpenPyqLibrary = { appSubRoute = "exam_pyq" },
                                    onOpenImprovement = { appSubRoute = "exam_improvement" },
                                    onOpenAdmin = { appSubRoute = "exam_admin" },
                                    verifiedAnswerIds = examVerifiedAnswerIds,
                                )
                                sub == "exam_cbt" -> CbtExamScreen(
                                    state = cbtState,
                                    onSelectResponse = examVm::selectOrUpdateResponse,
                                    onClearResponse = examVm::clearCurrentResponse,
                                    onToggleMarkForReview = examVm::toggleMarkForReview,
                                    onJumpToQuestion = examVm::jumpToQuestion,
                                    onSaveAndExit = {
                                        examVm.saveAndExitToBackground(isLeavingForeground = true) {
                                            appSubRoute = "exam_centre"
                                        }
                                    },
                                    onLifecyclePause = { examVm.saveAndExitToBackground(isLeavingForeground = true) },
                                    onLifecycleResume = {
                                        cbtState.session?.id?.let { examVm.openSession(it) }
                                    },
                                    onSubmitExam = {
                                        examVm.submitActiveExam(autoSubmitted = false) {
                                            appSubRoute = "exam_result"
                                        }
                                    },
                                    onMissingContent = examVm::logMissingContentError,
                                )
                                sub == "exam_result" -> {
                                    val pairedId = remember(reviewState.result?.sessionId, allExamSessions) {
                                        val cur = allExamSessions.firstOrNull { it.id == reviewState.result?.sessionId }
                                        cur?.pairedSessionId?.takeIf { pid ->
                                            allExamSessions.any { it.id == pid && it.status == "IN_PROGRESS" }
                                        }
                                    }
                                    ExamResultReviewScreen(
                                        reviewState = reviewState,
                                        onBack = { examVm.clearReview(); appSubRoute = "exam_centre" },
                                        onAddToErrorNotebook = { subj, chap, topic, cat, qRef, mistake, sol, sugg ->
                                            vm.saveError(
                                                subject = subj,
                                                chapterName = chap,
                                                topicName = topic,
                                                category = cat,
                                                questionRef = qRef,
                                                studentMistake = mistake,
                                                correctSolution = sol,
                                                revisionSuggestion = sugg,
                                                revisionStatus = "OPEN",
                                            )
                                        },
                                        pairedPaperId = pairedId,
                                        onOpenPairedPaper = { pid ->
                                            examVm.openSession(pid) { appSubRoute = "exam_cbt" }
                                        },
                                    )
                                }
                                sub == "exam_improvement" -> ImprovementCentreScreen(
                                    results = examResults,
                                    errorRecords = errors,
                                    onBack = { appSubRoute = "exam_centre" },
                                    onLaunchCustomPractice = { req ->
                                        examVm.startNewExam(req) { appSubRoute = "exam_cbt" }
                                    },
                                )
                                sub == "exam_pyq" -> PyqLibraryScreen(
                                    pyqSources = pyqSources,
                                    questions = examQuestions,
                                    onToggleBookmark = examVm::toggleBookmark,
                                    onBack = { appSubRoute = "exam_centre" },
                                    revealedAnswers = practiceRevealedAnswers,
                                    onRequestRevealAnswer = examVm::loadPracticeAnswerOnDemand,
                                    onMissingContent = examVm::logMissingContentError,
                                    onAddToErrorNotebook = { subj, chap, topic, cat, qRef, mistake, sol, sugg ->
                                        vm.saveError(
                                            subject = subj,
                                            chapterName = chap,
                                            topicName = topic,
                                            category = cat,
                                            questionRef = qRef,
                                            studentMistake = mistake,
                                            correctSolution = sol,
                                            revisionSuggestion = sugg,
                                            revisionStatus = "OPEN",
                                        )
                                    },
                                )
                                sub == "exam_admin" -> AdminContentScreen(
                                    syllabusVersions = examSyllabusVersions,
                                    blueprints = examBlueprints,
                                    questions = examQuestions,
                                    auditLogs = examAuditLogs,
                                    onBack = { appSubRoute = "exam_centre" },
                                    syllabusChapters = examSyllabusChapters,
                                    verifiedAnswerIds = examVerifiedAnswerIds,
                                )
                                sub.startsWith("public:") -> PublicInfoScreen(
                                    pageKey = sub.removePrefix("public:"),
                                    onBack = { appSubRoute = null },
                                    onSubmitSupport = vm::submitFeedback,
                                )
                            }
                        }
                    }
                } else {
                    val tabBody: @Composable (Modifier) -> Unit = { mod ->
                        Box(modifier = mod) {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = {
                                    fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                                },
                                label = "mainTabContent",
                            ) { tab ->
                                when (tab) {
                                    MainTab.OVERVIEW -> OverviewScreen(
                                        profile = profile,
                                        examTargets = examTargets,
                                        tasks = tasks,
                                        syllabus = syllabus,
                                        revisions = revisions,
                                        tests = tests,
                                        sessions = sessions,
                                        syncState = syncState,
                                        unreadNotifications = unreadNotifications,
                                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                                        onToggleTask = vm::toggleTaskCompleted,
                                        onOpenStudy = { navigateTab(MainTab.STUDY) },
                                        onOpenSyllabus = { appSubRoute = "syllabus" },
                                        onOpenRevisions = { appSubRoute = "revisions" },
                                        onOpenTests = { navigateTab(MainTab.TESTS) },
                                        onOpenFocus = { navigateTab(MainTab.FOCUS) },
                                        onOpenErrors = { appSubRoute = "errors" },
                                        onOpenRelief = { appSubRoute = "relief" },
                                        onOpenNotifications = { appSubRoute = "notifications" },
                                        onSyncTap = vm::triggerSyncNow,
                                    )
                                    MainTab.STUDY -> StudyHubScreen(
                                        tasks = tasks,
                                        revisions = revisions,
                                        tests = tests,
                                        examTargets = examTargets,
                                        onSaveTask = vm::saveTask,
                                        onToggleTask = vm::toggleTaskCompleted,
                                        onDeleteTask = vm::deleteTask,
                                        onOpenSyllabus = { appSubRoute = "syllabus" },
                                        onOpenRevisions = { appSubRoute = "revisions" },
                                        onOpenErrors = { appSubRoute = "errors" },
                                        onOpenResources = { appSubRoute = "resources" },
                                    )
                                    MainTab.TESTS -> TestsAnalyticsScreen(
                                        tests = tests,
                                        onSaveTest = vm::saveTest,
                                        onDeleteTest = vm::deleteTest,
                                        onOpenTestCentre = { appSubRoute = "exam_centre" },
                                        activeCbtCount = activeExamSessions.size,
                                        onResumeCbt = {
                                            activeExamSessions.firstOrNull()?.let {
                                                examVm.openSession(it.id) { appSubRoute = "exam_cbt" }
                                            }
                                        },
                                    )
                                    MainTab.FOCUS -> FocusStudioScreen(
                                        timerState = focusState,
                                        sessions = sessions,
                                        onSetMode = vm::setFocusMode,
                                        onSetSubject = vm::setFocusSubject,
                                        onSetDuration = vm::setFocusDuration,
                                        onPlayPause = vm::startOrPauseTimer,
                                        onFinishSave = vm::finishAndSaveTimerSession,
                                        onReset = vm::resetTimer,
                                        onDeleteSession = vm::deleteSession,
                                    )
                                    MainTab.MORE -> MoreHubScreen(
                                        profile = profile,
                                        syncState = syncState,
                                        unreadNotifications = unreadNotifications,
                                        onNavigate = { appSubRoute = it },
                                        onOpenPublicPage = { appSubRoute = "public:$it" },
                                    )
                                }
                            }
                        }
                    }

                    if (useRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing),
                        ) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = tab == activeTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab) },
                                        icon = {
                                            Icon(
                                                if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label) },
                                    )
                                }
                            }
                            tabBody(Modifier.weight(1f).fillMaxSize())
                        }
                    } else {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    windowInsets = WindowInsets.navigationBars,
                                    tonalElevation = 0.dp,
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = tab == activeTab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTab(tab) },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.activeIcon else tab.inactiveIcon,
                                                    contentDescription = tab.label,
                                                )
                                            },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                unselectedIconColor = AspirraThemeTokens.colors.textMuted,
                                                unselectedTextColor = AspirraThemeTokens.colors.textMuted,
                                            ),
                                        )
                                    }
                                }
                            },
                        ) { innerPadding ->
                            tabBody(Modifier.fillMaxSize().padding(innerPadding))
                        }
                    }
                }
            }
        }
    }
}
