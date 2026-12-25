package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    fun observeProfile(id: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    suspend fun getProfileOnce(id: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile WHERE id = :id")
    suspend fun deleteProfile(id: String)

    @Query("SELECT * FROM exam_targets WHERE userId = :userId ORDER BY targetDateEpochDay ASC")
    fun observeExamTargets(userId: String): Flow<List<ExamTargetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamTarget(target: ExamTargetEntity)

    @Query("DELETE FROM exam_targets WHERE id = :id AND userId = :userId")
    suspend fun deleteExamTarget(id: String, userId: String)

    @Query("DELETE FROM exam_targets WHERE userId = :userId")
    suspend fun clearExamTargets(userId: String)
}

@Dao
interface StudyDao {
    @Query("SELECT * FROM study_tasks WHERE userId = :userId ORDER BY isCompleted ASC, scheduledDateEpochDay ASC, updatedAt DESC")
    fun observeTasks(userId: String): Flow<List<StudyTaskEntity>>

    @Query("SELECT * FROM study_tasks WHERE userId = :userId")
    suspend fun getTasksOnce(userId: String): List<StudyTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: StudyTaskEntity)

    @Query("DELETE FROM study_tasks WHERE id = :id AND userId = :userId")
    suspend fun deleteTask(id: String, userId: String)

    @Query("DELETE FROM study_tasks WHERE userId = :userId")
    suspend fun clearTasks(userId: String)

    @Query("SELECT * FROM syllabus_chapters WHERE userId = :userId ORDER BY subject ASC, unitName ASC, chapterName ASC")
    fun observeSyllabus(userId: String): Flow<List<SyllabusChapterEntity>>

    @Query("SELECT COUNT(*) FROM syllabus_chapters WHERE userId = :userId")
    suspend fun countSyllabus(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapters(chapters: List<SyllabusChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: SyllabusChapterEntity)

    @Query("DELETE FROM syllabus_chapters WHERE userId = :userId")
    suspend fun clearSyllabus(userId: String)

    @Query("SELECT * FROM revision_records WHERE userId = :userId ORDER BY isCompleted ASC, scheduledDateEpochDay ASC")
    fun observeRevisions(userId: String): Flow<List<RevisionRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRevision(record: RevisionRecordEntity)

    @Query("DELETE FROM revision_records WHERE id = :id AND userId = :userId")
    suspend fun deleteRevision(id: String, userId: String)

    @Query("DELETE FROM revision_records WHERE userId = :userId")
    suspend fun clearRevisions(userId: String)

    @Query("SELECT * FROM error_records WHERE userId = :userId ORDER BY isResolved ASC, updatedAt DESC")
    fun observeErrors(userId: String): Flow<List<ErrorRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertError(record: ErrorRecordEntity)

    @Query("DELETE FROM error_records WHERE id = :id AND userId = :userId")
    suspend fun deleteError(id: String, userId: String)

    @Query("DELETE FROM error_records WHERE userId = :userId")
    suspend fun clearErrors(userId: String)

    @Query("SELECT * FROM notes_resources WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeResources(userId: String): Flow<List<NoteResourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResource(resource: NoteResourceEntity)

    @Query("DELETE FROM notes_resources WHERE id = :id AND userId = :userId")
    suspend fun deleteResource(id: String, userId: String)

    @Query("DELETE FROM notes_resources WHERE userId = :userId")
    suspend fun clearResources(userId: String)
}

@Dao
interface AnalyticsFocusDao {
    @Query("SELECT * FROM test_records WHERE userId = :userId ORDER BY testDateEpochDay DESC, updatedAt DESC")
    fun observeTests(userId: String): Flow<List<TestRecordEntity>>

    @Query("SELECT * FROM test_records WHERE userId = :userId")
    suspend fun getTestsOnce(userId: String): List<TestRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTest(test: TestRecordEntity)

    @Query("DELETE FROM test_records WHERE id = :id AND userId = :userId")
    suspend fun deleteTest(id: String, userId: String)

    @Query("DELETE FROM test_records WHERE userId = :userId")
    suspend fun clearTests(userId: String)

    @Query("SELECT * FROM study_sessions WHERE userId = :userId ORDER BY startedAt DESC")
    fun observeSessions(userId: String): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE userId = :userId")
    suspend fun getSessionsOnce(userId: String): List<StudySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: StudySessionEntity)

    @Query("DELETE FROM study_sessions WHERE id = :id AND userId = :userId")
    suspend fun deleteSession(id: String, userId: String)

    @Query("DELETE FROM study_sessions WHERE userId = :userId")
    suspend fun clearSessions(userId: String)
}

@Dao
interface HabitsReliefDao {
    @Query("SELECT * FROM habits WHERE userId = :userId ORDER BY createdAt ASC")
    fun observeHabits(userId: String): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id AND userId = :userId")
    suspend fun deleteHabit(id: String, userId: String)

    @Query("DELETE FROM habits WHERE userId = :userId")
    suspend fun clearHabits(userId: String)

    @Query("SELECT * FROM habit_completions WHERE userId = :userId ORDER BY dateEpochDay DESC")
    fun observeHabitCompletions(userId: String): Flow<List<HabitCompletionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(item: HabitCompletionEntity)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND dateEpochDay = :day AND userId = :userId")
    suspend fun deleteCompletion(habitId: String, day: Long, userId: String)

    @Query("DELETE FROM habit_completions WHERE userId = :userId")
    suspend fun clearCompletions(userId: String)

    @Query("SELECT * FROM goals WHERE userId = :userId ORDER BY isCompleted ASC, updatedAt DESC")
    fun observeGoals(userId: String): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id AND userId = :userId")
    suspend fun deleteGoal(id: String, userId: String)

    @Query("DELETE FROM goals WHERE userId = :userId")
    suspend fun clearGoals(userId: String)

    @Query("SELECT * FROM mood_entries WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeMoods(userId: String): Flow<List<MoodEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMood(entry: MoodEntryEntity)

    @Query("DELETE FROM mood_entries WHERE userId = :userId")
    suspend fun clearMoods(userId: String)

    @Query("SELECT * FROM journal_entries WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeJournals(userId: String): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournal(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id AND userId = :userId")
    suspend fun deleteJournal(id: String, userId: String)

    @Query("DELETE FROM journal_entries WHERE userId = :userId")
    suspend fun clearJournals(userId: String)

    @Query("SELECT * FROM notifications_log WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(item: NotificationItemEntity)

    @Query("UPDATE notifications_log SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: String)

    @Query("DELETE FROM notifications_log WHERE userId = :userId")
    suspend fun clearNotifications(userId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: FeedbackEntity)

    @Query("SELECT * FROM pending_sync ORDER BY createdAt ASC")
    fun observePendingSync(): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync ORDER BY createdAt ASC")
    suspend fun getPendingSyncOnce(): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSync(item: PendingSyncEntity)

    @Query("DELETE FROM pending_sync WHERE id = :id")
    suspend fun deleteSyncItem(id: String)

    @Query("DELETE FROM pending_sync")
    suspend fun clearPendingSync()
}
