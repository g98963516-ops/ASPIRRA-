package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

private fun newId(): String = UUID.randomUUID().toString()

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_user",
    val displayName: String = "Aspirant",
    val email: String = "",
    val isSupabaseAccount: Boolean = false,
    val studentClass: String = "CLASS_11",
    val examType: String = "BOTH",
    val targetYear: String = "2027",
    val studyMode: String = "SELF_STUDY",
    val institute: String = "PRIVATE",
    val onboardingCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "exam_targets")
data class ExamTargetEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val name: String,
    val examType: String,
    val targetDateEpochDay: Long,
    val isEstimated: Boolean = true,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val title: String,
    val subject: String = "PHYSICS",
    val kind: String = "PLANNER", // PLANNER, HOMEWORK, BACKLOG
    val priority: String = "MEDIUM", // HIGH, MEDIUM, LOW
    val scheduledDateEpochDay: Long,
    val allocatedMinutes: Int = 60,
    val isCompleted: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "syllabus_chapters")
data class SyllabusChapterEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val subject: String,
    val unitName: String,
    val chapterName: String,
    val totalTopics: Int = 4,
    val completedTopics: Int = 0,
    val status: String = "NOT_STARTED", // NOT_STARTED, IN_PROGRESS, COMPLETED
    val isRevisionDue: Boolean = false,
    val lastRevisedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "revision_records")
data class RevisionRecordEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val subject: String,
    val chapterName: String,
    val scheduledDateEpochDay: Long,
    val cycleNumber: Int = 1,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "error_records")
data class ErrorRecordEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val subject: String,
    val chapterName: String,
    val category: String = "CONCEPTUAL",
    val summary: String,
    val correctionNote: String = "",
    val isResolved: Boolean = false,
    val repeatCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // Added in DB v2 via non-destructive MIGRATION_1_2
    val topicName: String = "",
    val questionRef: String = "",
    val studentMistake: String = "",
    val revisionSuggestion: String = "",
    val revisionStatus: String = "OPEN", // OPEN, REVIEWED, RESOLVED
)

@Entity(tableName = "notes_resources")
data class NoteResourceEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val subject: String,
    val chapterName: String,
    val title: String,
    val content: String,
    val resourceType: String = "NOTE",
    val linkUrl: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "test_records")
data class TestRecordEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val title: String,
    val examType: String = "JEE_MAIN", // JEE_MAIN, JEE_ADVANCED
    val testDateEpochDay: Long,
    val physicsMarks: Float = 0f,
    val physicsMax: Float = 100f,
    val chemistryMarks: Float = 0f,
    val chemistryMax: Float = 100f,
    val mathMarks: Float = 0f,
    val mathMax: Float = 100f,
    val attemptedQuestions: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val notes: String = "",
    val isPrivate: Boolean = true,
    val isUpcoming: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val subject: String,
    val mode: String = "FOCUS", // FOCUS, STOPWATCH, BREAK
    val durationSeconds: Int,
    val startedAt: Long,
    val endedAt: Long,
    val dateEpochDay: Long,
    val notes: String = "",
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val title: String,
    val subjectHint: String = "GENERAL",
    val targetDaysPerWeek: Int = 7,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "habit_completions")
data class HabitCompletionEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val habitId: String,
    val dateEpochDay: Long,
    val completedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val title: String,
    val scope: String = "DAILY", // DAILY, WEEKLY, LONG_TERM
    val subject: String = "GENERAL",
    val targetValue: Int = 1,
    val currentValue: Int = 0,
    val unitLabel: String = "tasks",
    val dueDateEpochDay: Long? = null,
    val isCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "mood_entries")
data class MoodEntryEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val mood: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val prompt: String = "",
    val body: String,
    val isPrivate: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notifications_log")
data class NotificationItemEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val category: String, // STUDY, HOMEWORK, REVISION, TEST, GOAL
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "feedback_submissions")
data class FeedbackEntity(
    @PrimaryKey val id: String = newId(),
    val userId: String = "local_user",
    val category: String,
    val message: String,
    val emailReply: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey val id: String = newId(),
    val tableName: String,
    val recordId: String,
    val operation: String, // UPSERT, DELETE
    val payloadJson: String,
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)
