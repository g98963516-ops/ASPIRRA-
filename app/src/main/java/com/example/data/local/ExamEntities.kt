package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

private fun newExamId(): String = UUID.randomUUID().toString()

/**
 * Versioned official syllabus catalogue metadata (separate trees for JEE Main & JEE Advanced).
 */
@Entity(tableName = "exam_syllabus_versions")
data class ExamSyllabusVersionEntity(
    @PrimaryKey val id: String, // e.g., "jee_main_2027_v1", "jee_adv_2026_v1"
    val examType: String, // JEE_MAIN, JEE_ADVANCED
    val versionCode: String, // e.g., "2027.1"
    val title: String,
    val officialSourceUrl: String,
    val lastVerifiedDate: String, // YYYY-MM-DD
    val notes: String = "",
    val isActive: Boolean = true,
)

/**
 * Versioned syllabus unit/chapter entry mapped to internal Class 11/12 classification.
 * Class 11/12 mapping is explicitly an internal educational classification, NOT an official NTA rule.
 */
@Entity(
    tableName = "exam_syllabus_chapters",
    indices = [Index("syllabusVersionId"), Index("subject")],
)
data class ExamSyllabusChapterEntity(
    @PrimaryKey val id: String,
    val syllabusVersionId: String,
    val examType: String, // JEE_MAIN, JEE_ADVANCED
    val subject: String, // PHYSICS, CHEMISTRY, MATHEMATICS
    val unitNumber: Int,
    val unitName: String,
    val chapterName: String,
    val subtopicsCsv: String, // Pipe-separated '|' official subtopics
    val internalClassLevel: String, // CLASS_11, CLASS_12, MIXED
    val isDeletedInVersion: Boolean = false,
)

/**
 * Versioned examination blueprint supporting JEE Main Paper 1 (fixed 2027 structure)
 * and variable JEE Advanced Paper 1 & Paper 2 patterns (never permanently hardcoded to 54 Qs).
 */
@Entity(tableName = "exam_blueprints")
data class ExamBlueprintEntity(
    @PrimaryKey val id: String,
    val examType: String, // JEE_MAIN, JEE_ADVANCED
    val examYear: String, // "2027", "2026", etc.
    val paperNumber: Int, // 1 or 2
    val title: String,
    val durationMinutes: Int,
    val description: String,
    val isOfficialPattern: Boolean = true,
    val sectionsJson: String, // Serialized list of ExamSectionBlueprint
    val syllabusVersionId: String,
)

/**
 * Question metadata & prompt ONLY — safe to display inside an active CBT session.
 * Correct answers and solutions are intentionally separated into [ExamQuestionAnswerEntity]
 * so active exam rendering never receives or exposes answer keys.
 */
@Entity(
    tableName = "exam_questions",
    indices = [Index("subject"), Index("chapterId"), Index("examType"), Index("contentKind")],
)
data class ExamQuestionEntity(
    @PrimaryKey val id: String = newExamId(),
    val syllabusVersionId: String,
    val examType: String, // JEE_MAIN, JEE_ADVANCED, BOTH
    val subject: String, // PHYSICS, CHEMISTRY, MATHEMATICS
    val internalClassLevel: String, // CLASS_11, CLASS_12
    val chapterId: String,
    val chapterName: String,
    val topicName: String,
    val difficulty: String, // EASY, MEDIUM, HARD
    val format: String, // SINGLE_CORRECT, MULTIPLE_CORRECT, NUMERICAL, MATCHING
    val statement: String,
    val optionsJson: String = "[]", // JSON array of {"key":"A","text":"..."}
    val matchingLeftJson: String = "[]", // JSON array for MATCHING format List-I
    val matchingRightJson: String = "[]", // JSON array for MATCHING format List-II
    val diagramHint: String = "", // Optional accessible diagram description or URL
    val positiveMarks: Float = 4f,
    val negativeMarks: Float = -1f,
    val partialMarkingRule: String = "NONE", // NONE, JEE_ADV_PLUS1_PER_CORRECT
    val unattemptedMarks: Float = 0f,
    val answerValidationRule: String = "EXACT", // EXACT, INTEGER, DECIMAL_TOL_0_01, DECIMAL_TOL_0_1
    val contentKind: String = "ORIGINAL_PRACTICE", // ORIGINAL_PRACTICE, AI_GENERATED_PRACTICE, LICENSED_PYQ
    val sourceName: String = "ASPIRRA Original Verified Bank",
    val sourceUrl: String = "",
    val pyqYear: String = "",
    val pyqSession: String = "",
    val pyqPaper: Int = 0,
    val pyqDate: String = "", // e.g., "04 April" (added DB v4)
    val pyqShift: String = "", // e.g., "Shift 1" (added DB v4)
    val diagramImageUrl: String = "", // Verified https:// image URL (added DB v4)
    val diagramVectorKey: String = "", // Built-in vector physics/chem/math diagram key (added DB v4)
    val contentErrorFlag: Boolean = false, // True if missing/invalid content logged (added DB v4)
    val permissionStatus: String = "ASPIRRA_ORIGINAL", // ASPIRRA_ORIGINAL, LICENSED_CONFIRMED, OPEN_OFFICIAL_SOURCE_ONLY
    val verificationStatus: String = "VERIFIED", // DRAFT, VERIFIED, REJECTED
    val isPublished: Boolean = true,
    val isBookmarked: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Isolated answer key & step-by-step solution table.
 * NEVER queried during an active examination session; read only during grading & post-submission review.
 */
@Entity(tableName = "exam_question_answers")
data class ExamQuestionAnswerEntity(
    @PrimaryKey val questionId: String,
    val correctAnswer: String, // e.g. "B", "A,C", "4.5", "A-2,B-1,C-4,D-3"
    val numericalValue: Double? = null,
    val numericalTolerance: Double = 0.0,
    val solutionText: String,
    val verifiedBy: String = "ASPIRRA Academic Review",
    val verifiedAt: String = "2026-12-25",
)

/**
 * Source-aware PYQ catalogue reference records.
 * When redistribution permission is not confirmed, items store official URLs only (no scraped PDFs).
 */
@Entity(tableName = "pyq_source_records")
data class PyqSourceRecordEntity(
    @PrimaryKey val id: String,
    val examType: String, // JEE_MAIN, JEE_ADVANCED
    val year: String,
    val sessionLabel: String, // e.g., "Session 1", "Paper 1 & 2"
    val paperNumber: Int = 1,
    val title: String,
    val officialUrl: String,
    val attribution: String,
    val permissionStatus: String, // OPEN_OFFICIAL_SOURCE_ONLY, LICENSED_CONFIRMED
    val licenceEvidence: String = "",
    val verifiedQuestionCount: Int = 0,
)

/**
 * Persisted active or completed CBT examination session with tamper-resistant timing metadata.
 */
@Entity(
    tableName = "exam_sessions",
    indices = [Index("userId"), Index("status")],
)
data class ExamSessionEntity(
    @PrimaryKey val id: String = newExamId(),
    val userId: String = "local_user",
    val title: String,
    val examType: String, // JEE_MAIN, JEE_ADVANCED
    val mode: String, // FULL_MOCK, SUBJECT_ONLY, MULTI_SUBJECT, CHAPTER_WISE, MULTI_CHAPTER, PYQ_PRACTICE, CUSTOM_PRACTICE
    val blueprintId: String,
    val syllabusVersionId: String,
    val paperNumber: Int = 1,
    val pairedSessionId: String? = null, // Links JEE Advanced Paper 1 <-> Paper 2
    val selectedSubjectsCsv: String,
    val selectedChapterIdsCsv: String,
    val questionIdsJson: String, // Ordered list of assembled question IDs
    val questionMetaJson: String = "[]", // Section & display metadata per question (NO answers!)
    val durationSeconds: Long,
    val startedAtWallMs: Long,
    val deadlineWallMs: Long,
    val anchorRealtimeMs: Long, // SystemClock.elapsedRealtime() when active run segment began
    val accumulatedElapsedSec: Long = 0L, // Monotonic elapsed seconds persisted across app backgrounding
    val submittedAtWallMs: Long? = null,
    val currentQuestionIndex: Int = 0,
    val status: String = "IN_PROGRESS", // IN_PROGRESS, SUBMITTED, AUTO_SUBMITTED
    val isOfficialFullSimulation: Boolean = false,
    val isShortageAdjusted: Boolean = false,
    val expectedQuestionCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Per-question saved answer & navigation state during an exam session.
 */
@Entity(
    tableName = "exam_answers",
    primaryKeys = ["sessionId", "questionId"],
    indices = [Index("sessionId")],
)
data class ExamAnswerEntity(
    val sessionId: String,
    val questionId: String,
    val responseText: String = "", // "B" or "A,C" or "12.5" or "A-2,B-1,C-4,D-3"
    val paletteState: String = "NOT_VISITED", // NOT_VISITED, NOT_ANSWERED, ANSWERED, MARKED_REVIEW, ANSWERED_MARKED
    val timeSpentSeconds: Long = 0L,
    val isCorrect: Boolean? = null, // Null while IN_PROGRESS — computed ONLY on submission
    val marksAwarded: Float = 0f,
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Final immutable examination result computed upon submission or expiry.
 */
@Entity(
    tableName = "exam_results",
    indices = [Index("userId"), Index("submittedAtWallMs")],
)
data class ExamResultEntity(
    @PrimaryKey val sessionId: String,
    val userId: String,
    val title: String,
    val examType: String,
    val mode: String,
    val blueprintId: String,
    val syllabusVersionId: String,
    val paperNumber: Int = 1,
    val totalScore: Float,
    val maxMarks: Float,
    val percentage: Float,
    val accuracy: Float,
    val totalQuestions: Int,
    val attemptedCount: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unattemptedCount: Int,
    val partialCount: Int = 0,
    val totalTimeSeconds: Long,
    val avgQuestionTimeSeconds: Float,
    val subjectBreakdownJson: String, // JSON array of SubjectScoreBreakdown
    val chapterBreakdownJson: String, // JSON array of ChapterScoreBreakdown
    val topicBreakdownJson: String, // JSON array of TopicScoreBreakdown
    val submittedAtWallMs: Long,
    val autoSubmitted: Boolean = false,
)

/**
 * Audit trail for administrative question bank imports, verifications, and blueprint updates.
 */
@Entity(tableName = "exam_audit_logs")
data class ExamAuditLogEntity(
    @PrimaryKey val id: String = newExamId(),
    val actorId: String,
    val action: String, // QUESTION_ADDED, QUESTION_VERIFIED, BLUEPRINT_UPDATED, SYLLABUS_VERIFIED, IMPORT_VALIDATED
    val targetId: String,
    val summary: String,
    val createdAt: Long = System.currentTimeMillis(),
)
