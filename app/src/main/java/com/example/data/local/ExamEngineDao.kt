package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamEngineDao {
    // Syllabus Versions & Chapters
    @Query("SELECT * FROM exam_syllabus_versions ORDER BY examType ASC, lastVerifiedDate DESC")
    fun observeSyllabusVersions(): Flow<List<ExamSyllabusVersionEntity>>

    @Query("SELECT COUNT(*) FROM exam_syllabus_versions")
    suspend fun countSyllabusVersions(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyllabusVersions(items: List<ExamSyllabusVersionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyllabusVersion(item: ExamSyllabusVersionEntity)

    @Query("SELECT * FROM exam_syllabus_chapters WHERE isDeletedInVersion = 0 ORDER BY examType ASC, subject ASC, unitNumber ASC")
    fun observeAllSyllabusChapters(): Flow<List<ExamSyllabusChapterEntity>>

    @Query("SELECT * FROM exam_syllabus_chapters WHERE examType = :examType AND isDeletedInVersion = 0 ORDER BY subject ASC, unitNumber ASC")
    suspend fun getSyllabusChaptersByExam(examType: String): List<ExamSyllabusChapterEntity>

    @Query("SELECT COUNT(*) FROM exam_syllabus_chapters")
    suspend fun countSyllabusChapters(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyllabusChapters(items: List<ExamSyllabusChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyllabusChapter(item: ExamSyllabusChapterEntity)

    // Blueprints
    @Query("SELECT * FROM exam_blueprints ORDER BY examType ASC, examYear DESC, paperNumber ASC")
    fun observeBlueprints(): Flow<List<ExamBlueprintEntity>>

    @Query("SELECT * FROM exam_blueprints WHERE id = :id LIMIT 1")
    suspend fun getBlueprintOnce(id: String): ExamBlueprintEntity?

    @Query("SELECT COUNT(*) FROM exam_blueprints")
    suspend fun countBlueprints(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlueprints(items: List<ExamBlueprintEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlueprint(item: ExamBlueprintEntity)

    // Question Bank (prompt metadata isolated from answer keys)
    @Query("SELECT * FROM exam_questions ORDER BY subject ASC, chapterName ASC, id ASC")
    fun observeAllQuestions(): Flow<List<ExamQuestionEntity>>

    @Query("SELECT * FROM exam_questions WHERE isPublished = 1 AND verificationStatus = 'VERIFIED'")
    suspend fun getPublishedVerifiedQuestions(): List<ExamQuestionEntity>

    @Query("SELECT * FROM exam_questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<String>): List<ExamQuestionEntity>

    @Query("SELECT * FROM exam_questions WHERE id = :id LIMIT 1")
    suspend fun getQuestionOnce(id: String): ExamQuestionEntity?

    @Query("SELECT COUNT(*) FROM exam_questions")
    suspend fun countQuestions(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(items: List<ExamQuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestion(item: ExamQuestionEntity)

    @Query("UPDATE exam_questions SET isBookmarked = :bookmarked, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setQuestionBookmarked(id: String, bookmarked: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM exam_questions WHERE id = :id")
    suspend fun deleteQuestion(id: String)

    // Answer keys (NEVER call during active exam UI!)
    @Query("SELECT * FROM exam_question_answers WHERE questionId IN (:ids)")
    suspend fun getAnswersByQuestionIds(ids: List<String>): List<ExamQuestionAnswerEntity>

    @Query("SELECT * FROM exam_question_answers WHERE questionId = :id LIMIT 1")
    suspend fun getAnswerOnce(id: String): ExamQuestionAnswerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestionAnswers(items: List<ExamQuestionAnswerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestionAnswer(item: ExamQuestionAnswerEntity)

    @Query("DELETE FROM exam_question_answers WHERE questionId = :id")
    suspend fun deleteQuestionAnswer(id: String)

    // PYQ Source Directory
    @Query("SELECT * FROM pyq_source_records ORDER BY examType ASC, year DESC, paperNumber ASC")
    fun observePyqSources(): Flow<List<PyqSourceRecordEntity>>

    @Query("SELECT COUNT(*) FROM pyq_source_records")
    suspend fun countPyqSources(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPyqSources(items: List<PyqSourceRecordEntity>)

    // Active & Completed Exam Sessions
    @Query("SELECT * FROM exam_sessions WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeSessionsForUser(userId: String): Flow<List<ExamSessionEntity>>

    @Query("SELECT * FROM exam_sessions WHERE userId = :userId AND status = 'IN_PROGRESS' ORDER BY updatedAt DESC")
    fun observeActiveSessions(userId: String): Flow<List<ExamSessionEntity>>

    @Query("SELECT * FROM exam_sessions WHERE id = :sessionId AND userId = :userId LIMIT 1")
    suspend fun getSessionOnce(sessionId: String, userId: String): ExamSessionEntity?

    @Query("SELECT * FROM exam_sessions WHERE userId = :userId")
    suspend fun getAllSessionsOnce(userId: String): List<ExamSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ExamSessionEntity)

    @Query("DELETE FROM exam_sessions WHERE id = :sessionId AND userId = :userId")
    suspend fun deleteSession(sessionId: String, userId: String)

    @Query("DELETE FROM exam_sessions WHERE userId = :userId")
    suspend fun clearSessionsForUser(userId: String)

    // Exam Answers
    @Query("SELECT * FROM exam_answers WHERE sessionId = :sessionId")
    fun observeAnswersForSession(sessionId: String): Flow<List<ExamAnswerEntity>>

    @Query("SELECT * FROM exam_answers WHERE sessionId = :sessionId")
    suspend fun getAnswersForSessionOnce(sessionId: String): List<ExamAnswerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnswer(answer: ExamAnswerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnswers(answers: List<ExamAnswerEntity>)

    @Query("DELETE FROM exam_answers WHERE sessionId = :sessionId")
    suspend fun clearAnswersForSession(sessionId: String)

    // Exam Results (immutable after grading)
    @Query("SELECT * FROM exam_results WHERE userId = :userId ORDER BY submittedAtWallMs DESC")
    fun observeResultsForUser(userId: String): Flow<List<ExamResultEntity>>

    @Query("SELECT * FROM exam_results WHERE sessionId = :sessionId AND userId = :userId LIMIT 1")
    suspend fun getResultOnce(sessionId: String, userId: String): ExamResultEntity?

    @Query("SELECT * FROM exam_results WHERE userId = :userId ORDER BY submittedAtWallMs ASC")
    suspend fun getAllResultsAsc(userId: String): List<ExamResultEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertResultImmutable(result: ExamResultEntity)

    @Query("DELETE FROM exam_results WHERE userId = :userId")
    suspend fun clearResultsForUser(userId: String)

    // Audit Logs
    @Query("SELECT * FROM exam_audit_logs ORDER BY createdAt DESC LIMIT 100")
    fun observeAuditLogs(): Flow<List<ExamAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: ExamAuditLogEntity)
}
