package com.example.data.repository

import android.content.Context
import com.example.data.local.AspirraDatabase
import com.example.data.local.ErrorRecordEntity
import com.example.data.local.ExamTargetEntity
import com.example.data.local.FeedbackEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitCompletionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.JeeSyllabusCatalog
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.local.NoteResourceEntity
import com.example.data.local.NotificationItemEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.local.RevisionRecordEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.SyllabusChapterEntity
import com.example.data.local.TestRecordEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.SyncState
import com.example.data.preferences.PreferencesRepository
import com.example.data.preferences.UserPrefs
import com.example.data.remote.RemoteResult
import com.example.data.remote.SupabaseClient
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class AspirraRepository(context: Context) {
    private val db = AspirraDatabase.getInstance(context)
    private val profileDao = db.profileDao()
    private val studyDao = db.studyDao()
    private val analyticsDao = db.analyticsFocusDao()
    private val habitsReliefDao = db.habitsReliefDao()

    val prefsRepository = PreferencesRepository(context)
    val supabaseClient = SupabaseClient()

    private val _syncState = MutableStateFlow(SyncState.OFFLINE_LOCAL)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    val prefsFlow: Flow<UserPrefs> = prefsRepository.prefsFlow

    fun observeProfile(userId: String): Flow<UserProfileEntity?> = profileDao.observeProfile(userId)
    fun observeExamTargets(userId: String): Flow<List<ExamTargetEntity>> = profileDao.observeExamTargets(userId)
    fun observeTasks(userId: String): Flow<List<StudyTaskEntity>> = studyDao.observeTasks(userId)
    fun observeSyllabus(userId: String): Flow<List<SyllabusChapterEntity>> = studyDao.observeSyllabus(userId)
    fun observeRevisions(userId: String): Flow<List<RevisionRecordEntity>> = studyDao.observeRevisions(userId)
    fun observeErrors(userId: String): Flow<List<ErrorRecordEntity>> = studyDao.observeErrors(userId)
    fun observeResources(userId: String): Flow<List<NoteResourceEntity>> = studyDao.observeResources(userId)
    fun observeTests(userId: String): Flow<List<TestRecordEntity>> = analyticsDao.observeTests(userId)
    fun observeSessions(userId: String): Flow<List<StudySessionEntity>> = analyticsDao.observeSessions(userId)
    fun observeHabits(userId: String): Flow<List<HabitEntity>> = habitsReliefDao.observeHabits(userId)
    fun observeHabitCompletions(userId: String): Flow<List<HabitCompletionEntity>> = habitsReliefDao.observeHabitCompletions(userId)
    fun observeGoals(userId: String): Flow<List<GoalEntity>> = habitsReliefDao.observeGoals(userId)
    fun observeMoods(userId: String): Flow<List<MoodEntryEntity>> = habitsReliefDao.observeMoods(userId)
    fun observeJournals(userId: String): Flow<List<JournalEntryEntity>> = habitsReliefDao.observeJournals(userId)
    fun observeNotifications(userId: String): Flow<List<NotificationItemEntity>> = habitsReliefDao.observeNotifications(userId)
    fun observePendingSync(): Flow<List<PendingSyncEntity>> = habitsReliefDao.observePendingSync()

    suspend fun ensureSeededForUser(userId: String) {
        if (userId.isBlank()) return
        if (profileDao.getProfileOnce(userId) == null) {
            profileDao.upsertProfile(UserProfileEntity(id = userId, displayName = "Aspirant"))
        }
        if (studyDao.countSyllabus(userId) == 0) {
            studyDao.upsertChapters(JeeSyllabusCatalog.buildInitialChapters(userId))
        }
    }

    suspend fun enterOfflineWorkspace() {
        prefsRepository.saveOfflineWorkspaceSession()
        ensureSeededForUser("local_user")
        _syncState.value = SyncState.OFFLINE_LOCAL
    }

    suspend fun signInWithSupabase(email: String, password: String): RemoteResult<String> {
        return when (val result = supabaseClient.signIn(email, password)) {
            is RemoteResult.Success -> {
                val session = result.data
                val uid = session.user?.id ?: return RemoteResult.Failure("Missing user ID from server.")
                val userEmail = session.user.email ?: email.trim()
                val token = session.accessToken ?: return RemoteResult.Failure("Missing session token.")
                prefsRepository.saveSupabaseSession(uid, userEmail, token, session.refreshToken.orEmpty())
                ensureSeededForUser(uid)
                val existing = profileDao.getProfileOnce(uid)
                if (existing != null) {
                    profileDao.upsertProfile(existing.copy(email = userEmail, isSupabaseAccount = true))
                }
                _syncState.value = SyncState.SYNCED
                flushSyncQueue()
                RemoteResult.Success(uid)
            }
            is RemoteResult.Failure -> result
        }
    }

    suspend fun registerWithSupabase(fullName: String, email: String, password: String): RemoteResult<String> {
        return when (val result = supabaseClient.signUp(email, password, fullName)) {
            is RemoteResult.Success -> {
                val session = result.data
                val uid = session.user?.id
                if (session.accessToken != null && uid != null) {
                    prefsRepository.saveSupabaseSession(uid, email.trim(), session.accessToken, session.refreshToken.orEmpty())
                    ensureSeededForUser(uid)
                    profileDao.upsertProfile(
                        UserProfileEntity(
                            id = uid,
                            displayName = fullName.trim().ifBlank { "Aspirant" },
                            email = email.trim(),
                            isSupabaseAccount = true,
                        ),
                    )
                    _syncState.value = SyncState.SYNCED
                    RemoteResult.Success("ACCOUNT_READY")
                } else {
                    RemoteResult.Success("VERIFY_EMAIL")
                }
            }
            is RemoteResult.Failure -> result
        }
    }

    suspend fun recoverPassword(email: String): RemoteResult<Unit> = supabaseClient.recoverPassword(email)

    suspend fun signOut() {
        val prefs = prefsFlow.first()
        if (prefs.supabaseAccessToken.isNotBlank()) {
            supabaseClient.logout(prefs.supabaseAccessToken)
        }
        prefsRepository.clearSession()
        _syncState.value = SyncState.OFFLINE_LOCAL
    }

    suspend fun saveProfileAndOnboarding(
        profile: UserProfileEntity,
        examTargets: List<ExamTargetEntity>,
    ) {
        profileDao.upsertProfile(profile.copy(onboardingCompleted = true, updatedAt = System.currentTimeMillis()))
        examTargets.forEach { profileDao.upsertExamTarget(it) }
        prefsRepository.setOnboardingComplete(true)
        enqueueIfCloud("profiles", profile.id, "UPSERT", JSONObject().apply {
            put("id", profile.id)
            put("display_name", profile.displayName)
            put("student_class", profile.studentClass)
            put("exam_type", profile.examType)
            put("target_year", profile.targetYear)
            put("study_mode", profile.studyMode)
            put("institute", profile.institute)
        }.toString())
        logNotification(
            userId = profile.id,
            category = "STUDY",
            title = "Workspace ready",
            message = "Your ${profile.examType.replace("_", " ")} plan for ${profile.targetYear} is set up. Add your first target in Study Planner.",
        )
    }

    suspend fun updateProfile(profile: UserProfileEntity) {
        profileDao.upsertProfile(profile.copy(updatedAt = System.currentTimeMillis()))
        enqueueIfCloud("profiles", profile.id, "UPSERT", JSONObject().apply {
            put("id", profile.id)
            put("display_name", profile.displayName)
            put("student_class", profile.studentClass)
            put("exam_type", profile.examType)
            put("target_year", profile.targetYear)
            put("study_mode", profile.studyMode)
            put("institute", profile.institute)
        }.toString())
    }

    suspend fun upsertExamTarget(target: ExamTargetEntity) {
        profileDao.upsertExamTarget(target.copy(updatedAt = System.currentTimeMillis()))
        enqueueIfCloud("exam_targets", target.id, "UPSERT", JSONObject().apply {
            put("id", target.id)
            put("user_id", target.userId)
            put("name", target.name)
            put("exam_type", target.examType)
            put("target_date_epoch_day", target.targetDateEpochDay)
            put("is_estimated", target.isEstimated)
        }.toString())
    }

    suspend fun deleteExamTarget(id: String, userId: String) {
        profileDao.deleteExamTarget(id, userId)
        enqueueIfCloud("exam_targets", id, "DELETE", "{}")
    }

    suspend fun upsertTask(task: StudyTaskEntity) {
        studyDao.upsertTask(task.copy(updatedAt = System.currentTimeMillis()))
        enqueueIfCloud("study_tasks", task.id, "UPSERT", JSONObject().apply {
            put("id", task.id)
            put("user_id", task.userId)
            put("title", task.title)
            put("subject", task.subject)
            put("kind", task.kind)
            put("priority", task.priority)
            put("scheduled_date_epoch_day", task.scheduledDateEpochDay)
            put("allocated_minutes", task.allocatedMinutes)
            put("is_completed", task.isCompleted)
            put("notes", task.notes)
        }.toString())
    }

    suspend fun deleteTask(id: String, userId: String) {
        studyDao.deleteTask(id, userId)
        enqueueIfCloud("study_tasks", id, "DELETE", "{}")
    }

    suspend fun updateChapter(chapter: SyllabusChapterEntity) {
        val status = when {
            chapter.completedTopics <= 0 -> "NOT_STARTED"
            chapter.completedTopics >= chapter.totalTopics -> "COMPLETED"
            else -> "IN_PROGRESS"
        }
        val updated = chapter.copy(status = status, updatedAt = System.currentTimeMillis())
        studyDao.upsertChapter(updated)
        enqueueIfCloud("syllabus_progress", updated.id, "UPSERT", JSONObject().apply {
            put("id", updated.id)
            put("user_id", updated.userId)
            put("subject", updated.subject)
            put("chapter_name", updated.chapterName)
            put("completed_topics", updated.completedTopics)
            put("total_topics", updated.totalTopics)
            put("status", updated.status)
        }.toString())
    }

    suspend fun upsertRevision(record: RevisionRecordEntity) {
        studyDao.upsertRevision(record.copy(updatedAt = System.currentTimeMillis()))
        enqueueIfCloud("revision_records", record.id, "UPSERT", JSONObject().apply {
            put("id", record.id)
            put("user_id", record.userId)
            put("subject", record.subject)
            put("chapter_name", record.chapterName)
            put("scheduled_date_epoch_day", record.scheduledDateEpochDay)
            put("cycle_number", record.cycleNumber)
            put("is_completed", record.isCompleted)
        }.toString())
    }

    suspend fun deleteRevision(id: String, userId: String) {
        studyDao.deleteRevision(id, userId)
        enqueueIfCloud("revision_records", id, "DELETE", "{}")
    }

    suspend fun upsertError(record: ErrorRecordEntity) {
        val normalizedStatus = if (record.isResolved) "RESOLVED" else record.revisionStatus.ifBlank { "OPEN" }
        val normalized = record.copy(
            revisionStatus = normalizedStatus,
            isResolved = normalizedStatus == "RESOLVED",
            updatedAt = System.currentTimeMillis(),
        )
        studyDao.upsertError(normalized)
        enqueueIfCloud("error_records", normalized.id, "UPSERT", JSONObject().apply {
            put("id", normalized.id)
            put("user_id", normalized.userId)
            put("subject", normalized.subject)
            put("chapter_name", normalized.chapterName)
            put("topic_name", normalized.topicName)
            put("category", normalized.category)
            put("summary", normalized.summary)
            put("question_ref", normalized.questionRef)
            put("student_mistake", normalized.studentMistake)
            put("correction_note", normalized.correctionNote)
            put("revision_suggestion", normalized.revisionSuggestion)
            put("revision_status", normalized.revisionStatus)
            put("is_resolved", normalized.isResolved)
            put("repeat_count", normalized.repeatCount)
        }.toString())
    }

    suspend fun deleteError(id: String, userId: String) {
        studyDao.deleteError(id, userId)
        enqueueIfCloud("error_records", id, "DELETE", "{}")
    }

    suspend fun upsertResource(resource: NoteResourceEntity) {
        studyDao.upsertResource(resource.copy(updatedAt = System.currentTimeMillis()))
        enqueueIfCloud("personal_notes", resource.id, "UPSERT", JSONObject().apply {
            put("id", resource.id)
            put("user_id", resource.userId)
            put("subject", resource.subject)
            put("chapter_name", resource.chapterName)
            put("title", resource.title)
            put("content", resource.content)
            put("resource_type", resource.resourceType)
            put("link_url", resource.linkUrl)
        }.toString())
    }

    suspend fun deleteResource(id: String, userId: String) {
        studyDao.deleteResource(id, userId)
        enqueueIfCloud("personal_notes", id, "DELETE", "{}")
    }

    suspend fun upsertTest(test: TestRecordEntity) {
        analyticsDao.upsertTest(test.copy(isPrivate = true, updatedAt = System.currentTimeMillis()))
        enqueueIfCloud("test_records", test.id, "UPSERT", JSONObject().apply {
            put("id", test.id)
            put("user_id", test.userId)
            put("title", test.title)
            put("exam_type", test.examType)
            put("test_date_epoch_day", test.testDateEpochDay)
            put("physics_marks", test.physicsMarks)
            put("chemistry_marks", test.chemistryMarks)
            put("math_marks", test.mathMarks)
            put("attempted", test.attemptedQuestions)
            put("correct_count", test.correctCount)
            put("incorrect_count", test.incorrectCount)
            put("is_private", true)
        }.toString())
    }

    suspend fun deleteTest(id: String, userId: String) {
        analyticsDao.deleteTest(id, userId)
        enqueueIfCloud("test_records", id, "DELETE", "{}")
    }

    suspend fun recordSession(session: StudySessionEntity) {
        analyticsDao.insertSession(session)
        enqueueIfCloud("study_sessions", session.id, "UPSERT", JSONObject().apply {
            put("id", session.id)
            put("user_id", session.userId)
            put("subject", session.subject)
            put("mode", session.mode)
            put("duration_seconds", session.durationSeconds)
            put("date_epoch_day", session.dateEpochDay)
        }.toString())
    }

    suspend fun deleteSession(id: String, userId: String) {
        analyticsDao.deleteSession(id, userId)
    }

    suspend fun upsertHabit(habit: HabitEntity) {
        habitsReliefDao.upsertHabit(habit)
        enqueueIfCloud("habit_records", habit.id, "UPSERT", JSONObject().apply {
            put("id", habit.id)
            put("user_id", habit.userId)
            put("title", habit.title)
            put("target_days_per_week", habit.targetDaysPerWeek)
        }.toString())
    }

    suspend fun deleteHabit(id: String, userId: String) {
        habitsReliefDao.deleteHabit(id, userId)
    }

    suspend fun toggleHabitCompletion(userId: String, habitId: String, day: Long, currentlyDone: Boolean) {
        if (currentlyDone) {
            habitsReliefDao.deleteCompletion(habitId, day, userId)
        } else {
            habitsReliefDao.insertCompletion(
                HabitCompletionEntity(userId = userId, habitId = habitId, dateEpochDay = day),
            )
        }
    }

    suspend fun upsertGoal(goal: GoalEntity) {
        habitsReliefDao.upsertGoal(goal.copy(updatedAt = System.currentTimeMillis()))
        enqueueIfCloud("study_goals", goal.id, "UPSERT", JSONObject().apply {
            put("id", goal.id)
            put("user_id", goal.userId)
            put("title", goal.title)
            put("scope", goal.scope)
            put("target_value", goal.targetValue)
            put("current_value", goal.currentValue)
            put("is_completed", goal.isCompleted)
        }.toString())
    }

    suspend fun deleteGoal(id: String, userId: String) {
        habitsReliefDao.deleteGoal(id, userId)
    }

    suspend fun recordMood(userId: String, mood: String, note: String) {
        habitsReliefDao.insertMood(MoodEntryEntity(userId = userId, mood = mood, note = note.trim()))
    }

    suspend fun saveJournal(userId: String, prompt: String, body: String) {
        habitsReliefDao.insertJournal(
            JournalEntryEntity(
                userId = userId,
                prompt = prompt.trim(),
                body = body.trim(),
                isPrivate = true,
            ),
        )
    }

    suspend fun deleteJournal(id: String, userId: String) {
        habitsReliefDao.deleteJournal(id, userId)
    }

    suspend fun logNotification(userId: String, category: String, title: String, message: String) {
        habitsReliefDao.insertNotification(
            NotificationItemEntity(userId = userId, category = category, title = title, message = message),
        )
    }

    suspend fun markAllNotificationsRead(userId: String) {
        habitsReliefDao.markAllRead(userId)
    }

    suspend fun submitFeedback(userId: String, category: String, message: String, replyEmail: String) {
        val entity = FeedbackEntity(
            userId = userId.ifBlank { "anonymous" },
            category = category,
            message = message.trim(),
            emailReply = replyEmail.trim(),
        )
        habitsReliefDao.insertFeedback(entity)
        enqueueIfCloud("feedback_submissions", entity.id, "UPSERT", JSONObject().apply {
            put("id", entity.id)
            put("category", entity.category)
            put("message", entity.message)
        }.toString())
    }

    suspend fun setTheme(theme: ThemePreference) = prefsRepository.setTheme(theme)
    suspend fun setReducedMotion(enabled: Boolean) = prefsRepository.setReducedMotion(enabled)

    private suspend fun enqueueIfCloud(table: String, recordId: String, operation: String, payloadJson: String) {
        val prefs = prefsFlow.first()
        if (!prefs.isOfflineWorkspace && supabaseClient.isConfigured && prefs.supabaseAccessToken.isNotBlank()) {
            habitsReliefDao.enqueueSync(
                PendingSyncEntity(
                    id = UUID.randomUUID().toString(),
                    tableName = table,
                    recordId = recordId,
                    operation = operation,
                    payloadJson = payloadJson,
                ),
            )
            _syncState.value = SyncState.PENDING
            flushSyncQueue()
        } else {
            _syncState.value = SyncState.OFFLINE_LOCAL
        }
    }

    suspend fun flushSyncQueue() {
        val prefs = prefsFlow.first()
        if (prefs.isOfflineWorkspace || !supabaseClient.isConfigured || prefs.supabaseAccessToken.isBlank()) {
            _syncState.value = SyncState.OFFLINE_LOCAL
            return
        }
        val queue = habitsReliefDao.getPendingSyncOnce()
        if (queue.isEmpty()) {
            _syncState.value = SyncState.SYNCED
            return
        }
        _syncState.value = SyncState.SYNCING
        var hadError = false
        for (item in queue) {
            val result = if (item.operation == "DELETE") {
                supabaseClient.deleteRecord(item.tableName, item.recordId, prefs.supabaseAccessToken)
            } else {
                supabaseClient.upsertRecord(item.tableName, item.payloadJson, prefs.supabaseAccessToken)
            }
            when (result) {
                is RemoteResult.Success -> habitsReliefDao.deleteSyncItem(item.id)
                is RemoteResult.Failure -> hadError = true
            }
        }
        if (hadError) {
            _syncState.value = SyncState.ERROR
        } else {
            _syncState.value = SyncState.SYNCED
            prefsRepository.updateLastSync(System.currentTimeMillis())
        }
    }

    suspend fun exportUserDataAsJson(userId: String): String {
        val root = JSONObject()
        val profile = profileDao.getProfileOnce(userId)
        root.put("exported_at", System.currentTimeMillis())
        root.put("app", "ASPIRRA")
        root.put("profile", JSONObject().apply {
            put("displayName", profile?.displayName ?: "")
            put("studentClass", profile?.studentClass ?: "")
            put("examType", profile?.examType ?: "")
            put("targetYear", profile?.targetYear ?: "")
            put("studyMode", profile?.studyMode ?: "")
        })
        root.put("tasks", JSONArray().apply {
            studyDao.getTasksOnce(userId).forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("subject", it.subject)
                    put("kind", it.kind)
                    put("priority", it.priority)
                    put("completed", it.isCompleted)
                })
            }
        })
        root.put("tests", JSONArray().apply {
            analyticsDao.getTestsOnce(userId).forEach {
                put(JSONObject().apply {
                    put("title", it.title)
                    put("examType", it.examType)
                    put("physics", it.physicsMarks)
                    put("chemistry", it.chemistryMarks)
                    put("math", it.mathMarks)
                    put("correct", it.correctCount)
                    put("incorrect", it.incorrectCount)
                })
            }
        })
        root.put("sessions_count", analyticsDao.getSessionsOnce(userId).size)
        return root.toString(2)
    }

    suspend fun deleteAllUserData(userId: String) {
        profileDao.deleteProfile(userId)
        profileDao.clearExamTargets(userId)
        studyDao.clearTasks(userId)
        studyDao.clearSyllabus(userId)
        studyDao.clearRevisions(userId)
        studyDao.clearErrors(userId)
        studyDao.clearResources(userId)
        analyticsDao.clearTests(userId)
        analyticsDao.clearSessions(userId)
        habitsReliefDao.clearHabits(userId)
        habitsReliefDao.clearCompletions(userId)
        habitsReliefDao.clearGoals(userId)
        habitsReliefDao.clearMoods(userId)
        habitsReliefDao.clearJournals(userId)
        habitsReliefDao.clearNotifications(userId)
        habitsReliefDao.clearPendingSync()
        val userExamSessions = db.examEngineDao().getAllSessionsOnce(userId)
        userExamSessions.forEach { db.examEngineDao().clearAnswersForSession(it.id) }
        db.examEngineDao().clearSessionsForUser(userId)
        db.examEngineDao().clearResultsForUser(userId)
        signOut()
    }
}
