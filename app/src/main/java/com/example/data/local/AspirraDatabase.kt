package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        ExamTargetEntity::class,
        StudyTaskEntity::class,
        SyllabusChapterEntity::class,
        RevisionRecordEntity::class,
        ErrorRecordEntity::class,
        NoteResourceEntity::class,
        TestRecordEntity::class,
        StudySessionEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        GoalEntity::class,
        MoodEntryEntity::class,
        JournalEntryEntity::class,
        NotificationItemEntity::class,
        FeedbackEntity::class,
        PendingSyncEntity::class,
        // JEE Examination Engine (added in DB v3 via MIGRATION_2_3)
        ExamSyllabusVersionEntity::class,
        ExamSyllabusChapterEntity::class,
        ExamBlueprintEntity::class,
        ExamQuestionEntity::class,
        ExamQuestionAnswerEntity::class,
        PyqSourceRecordEntity::class,
        ExamSessionEntity::class,
        ExamAnswerEntity::class,
        ExamResultEntity::class,
        ExamAuditLogEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class AspirraDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun studyDao(): StudyDao
    abstract fun analyticsFocusDao(): AnalyticsFocusDao
    abstract fun habitsReliefDao(): HabitsReliefDao
    abstract fun examEngineDao(): ExamEngineDao

    companion object {
        @Volatile
        private var instance: AspirraDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE error_records ADD COLUMN topicName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE error_records ADD COLUMN questionRef TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE error_records ADD COLUMN studentMistake TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE error_records ADD COLUMN revisionSuggestion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE error_records ADD COLUMN revisionStatus TEXT NOT NULL DEFAULT 'OPEN'")
                // Backfill revisionStatus cleanly from legacy isResolved boolean without losing data
                db.execSQL("UPDATE error_records SET revisionStatus = 'RESOLVED' WHERE isResolved = 1")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_syllabus_versions (
                        id TEXT NOT NULL PRIMARY KEY,
                        examType TEXT NOT NULL,
                        versionCode TEXT NOT NULL,
                        title TEXT NOT NULL,
                        officialSourceUrl TEXT NOT NULL,
                        lastVerifiedDate TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        isActive INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_syllabus_chapters (
                        id TEXT NOT NULL PRIMARY KEY,
                        syllabusVersionId TEXT NOT NULL,
                        examType TEXT NOT NULL,
                        subject TEXT NOT NULL,
                        unitNumber INTEGER NOT NULL,
                        unitName TEXT NOT NULL,
                        chapterName TEXT NOT NULL,
                        subtopicsCsv TEXT NOT NULL,
                        internalClassLevel TEXT NOT NULL,
                        isDeletedInVersion INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_syllabus_chapters_syllabusVersionId ON exam_syllabus_chapters(syllabusVersionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_syllabus_chapters_subject ON exam_syllabus_chapters(subject)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_blueprints (
                        id TEXT NOT NULL PRIMARY KEY,
                        examType TEXT NOT NULL,
                        examYear TEXT NOT NULL,
                        paperNumber INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        description TEXT NOT NULL,
                        isOfficialPattern INTEGER NOT NULL,
                        sectionsJson TEXT NOT NULL,
                        syllabusVersionId TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_questions (
                        id TEXT NOT NULL PRIMARY KEY,
                        syllabusVersionId TEXT NOT NULL,
                        examType TEXT NOT NULL,
                        subject TEXT NOT NULL,
                        internalClassLevel TEXT NOT NULL,
                        chapterId TEXT NOT NULL,
                        chapterName TEXT NOT NULL,
                        topicName TEXT NOT NULL,
                        difficulty TEXT NOT NULL,
                        format TEXT NOT NULL,
                        statement TEXT NOT NULL,
                        optionsJson TEXT NOT NULL,
                        matchingLeftJson TEXT NOT NULL,
                        matchingRightJson TEXT NOT NULL,
                        diagramHint TEXT NOT NULL,
                        positiveMarks REAL NOT NULL,
                        negativeMarks REAL NOT NULL,
                        partialMarkingRule TEXT NOT NULL,
                        unattemptedMarks REAL NOT NULL,
                        answerValidationRule TEXT NOT NULL,
                        contentKind TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        sourceUrl TEXT NOT NULL,
                        pyqYear TEXT NOT NULL,
                        pyqSession TEXT NOT NULL,
                        pyqPaper INTEGER NOT NULL,
                        permissionStatus TEXT NOT NULL,
                        verificationStatus TEXT NOT NULL,
                        isPublished INTEGER NOT NULL,
                        isBookmarked INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_questions_subject ON exam_questions(subject)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_questions_chapterId ON exam_questions(chapterId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_questions_examType ON exam_questions(examType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_questions_contentKind ON exam_questions(contentKind)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_question_answers (
                        questionId TEXT NOT NULL PRIMARY KEY,
                        correctAnswer TEXT NOT NULL,
                        numericalValue REAL,
                        numericalTolerance REAL NOT NULL,
                        solutionText TEXT NOT NULL,
                        verifiedBy TEXT NOT NULL,
                        verifiedAt TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pyq_source_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        examType TEXT NOT NULL,
                        year TEXT NOT NULL,
                        sessionLabel TEXT NOT NULL,
                        paperNumber INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        officialUrl TEXT NOT NULL,
                        attribution TEXT NOT NULL,
                        permissionStatus TEXT NOT NULL,
                        licenceEvidence TEXT NOT NULL,
                        verifiedQuestionCount INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_sessions (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        examType TEXT NOT NULL,
                        mode TEXT NOT NULL,
                        blueprintId TEXT NOT NULL,
                        syllabusVersionId TEXT NOT NULL,
                        paperNumber INTEGER NOT NULL,
                        pairedSessionId TEXT,
                        selectedSubjectsCsv TEXT NOT NULL,
                        selectedChapterIdsCsv TEXT NOT NULL,
                        questionIdsJson TEXT NOT NULL,
                        questionMetaJson TEXT NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        startedAtWallMs INTEGER NOT NULL,
                        deadlineWallMs INTEGER NOT NULL,
                        anchorRealtimeMs INTEGER NOT NULL,
                        accumulatedElapsedSec INTEGER NOT NULL,
                        submittedAtWallMs INTEGER,
                        currentQuestionIndex INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        isOfficialFullSimulation INTEGER NOT NULL,
                        isShortageAdjusted INTEGER NOT NULL,
                        expectedQuestionCount INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_sessions_userId ON exam_sessions(userId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_sessions_status ON exam_sessions(status)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_answers (
                        sessionId TEXT NOT NULL,
                        questionId TEXT NOT NULL,
                        responseText TEXT NOT NULL,
                        paletteState TEXT NOT NULL,
                        timeSpentSeconds INTEGER NOT NULL,
                        isCorrect INTEGER,
                        marksAwarded REAL NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(sessionId, questionId)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_answers_sessionId ON exam_answers(sessionId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_results (
                        sessionId TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        examType TEXT NOT NULL,
                        mode TEXT NOT NULL,
                        blueprintId TEXT NOT NULL,
                        syllabusVersionId TEXT NOT NULL,
                        paperNumber INTEGER NOT NULL,
                        totalScore REAL NOT NULL,
                        maxMarks REAL NOT NULL,
                        percentage REAL NOT NULL,
                        accuracy REAL NOT NULL,
                        totalQuestions INTEGER NOT NULL,
                        attemptedCount INTEGER NOT NULL,
                        correctCount INTEGER NOT NULL,
                        incorrectCount INTEGER NOT NULL,
                        unattemptedCount INTEGER NOT NULL,
                        partialCount INTEGER NOT NULL,
                        totalTimeSeconds INTEGER NOT NULL,
                        avgQuestionTimeSeconds REAL NOT NULL,
                        subjectBreakdownJson TEXT NOT NULL,
                        chapterBreakdownJson TEXT NOT NULL,
                        topicBreakdownJson TEXT NOT NULL,
                        submittedAtWallMs INTEGER NOT NULL,
                        autoSubmitted INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_results_userId ON exam_results(userId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_results_submittedAtWallMs ON exam_results(submittedAtWallMs)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_audit_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        actorId TEXT NOT NULL,
                        action TEXT NOT NULL,
                        targetId TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exam_questions ADD COLUMN pyqDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exam_questions ADD COLUMN pyqShift TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exam_questions ADD COLUMN diagramImageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exam_questions ADD COLUMN diagramVectorKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exam_questions ADD COLUMN contentErrorFlag INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AspirraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AspirraDatabase::class.java,
                    "aspirra_local.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

/**
 * Real JEE Physics, Chemistry & Mathematics syllabus catalog (no fake scores or fake user progress).
 * All chapters start cleanly as NOT_STARTED so every statistic reflects genuine student input.
 */
object JeeSyllabusCatalog {
    fun buildInitialChapters(userId: String): List<SyllabusChapterEntity> {
        val entries = listOf(
            // Physics
            Triple("PHYSICS", "Mechanics", "Units, Dimensions & Errors" to 4),
            Triple("PHYSICS", "Mechanics", "Kinematics (1D & 2D)" to 5),
            Triple("PHYSICS", "Mechanics", "Laws of Motion & Friction" to 5),
            Triple("PHYSICS", "Mechanics", "Work, Energy & Power" to 4),
            Triple("PHYSICS", "Mechanics", "Centre of Mass & Collisions" to 4),
            Triple("PHYSICS", "Mechanics", "Rotational Motion" to 6),
            Triple("PHYSICS", "Mechanics", "Gravitation" to 4),
            Triple("PHYSICS", "Properties & Thermo", "Mechanical Properties of Solids & Fluids" to 5),
            Triple("PHYSICS", "Properties & Thermo", "Thermal Properties & KTG" to 4),
            Triple("PHYSICS", "Properties & Thermo", "Thermodynamics" to 5),
            Triple("PHYSICS", "Waves & SHM", "Oscillations (SHM)" to 4),
            Triple("PHYSICS", "Waves & SHM", "Waves & Sound" to 4),
            Triple("PHYSICS", "Electromagnetism", "Electrostatics & Capacitance" to 6),
            Triple("PHYSICS", "Electromagnetism", "Current Electricity" to 5),
            Triple("PHYSICS", "Electromagnetism", "Moving Charges & Magnetism" to 5),
            Triple("PHYSICS", "Electromagnetism", "EMI & Alternating Current" to 5),
            Triple("PHYSICS", "Optics & Modern", "Ray & Wave Optics" to 6),
            Triple("PHYSICS", "Optics & Modern", "Modern Physics & Semiconductors" to 6),

            // Chemistry
            Triple("CHEMISTRY", "Physical Chemistry", "Mole Concept & Stoichiometry" to 4),
            Triple("CHEMISTRY", "Physical Chemistry", "Atomic Structure" to 5),
            Triple("CHEMISTRY", "Physical Chemistry", "Chemical Thermodynamics" to 5),
            Triple("CHEMISTRY", "Physical Chemistry", "Chemical & Ionic Equilibrium" to 6),
            Triple("CHEMISTRY", "Physical Chemistry", "Solutions & Colligative Properties" to 4),
            Triple("CHEMISTRY", "Physical Chemistry", "Electrochemistry" to 5),
            Triple("CHEMISTRY", "Physical Chemistry", "Chemical Kinetics" to 4),
            Triple("CHEMISTRY", "Inorganic Chemistry", "Periodic Classification" to 4),
            Triple("CHEMISTRY", "Inorganic Chemistry", "Chemical Bonding" to 6),
            Triple("CHEMISTRY", "Inorganic Chemistry", "Coordination Compounds" to 5),
            Triple("CHEMISTRY", "Inorganic Chemistry", "p-Block & d/f-Block Elements" to 6),
            Triple("CHEMISTRY", "Organic Chemistry", "GOC & Isomerism" to 6),
            Triple("CHEMISTRY", "Organic Chemistry", "Hydrocarbons" to 5),
            Triple("CHEMISTRY", "Organic Chemistry", "Haloalkanes & Haloarenes" to 4),
            Triple("CHEMISTRY", "Organic Chemistry", "Alcohols, Phenols & Ethers" to 5),
            Triple("CHEMISTRY", "Organic Chemistry", "Carbonyl Compounds & Carboxylic Acids" to 6),
            Triple("CHEMISTRY", "Organic Chemistry", "Amines & Biomolecules" to 5),

            // Mathematics
            Triple("MATHEMATICS", "Algebra", "Quadratic Equations & Inequalities" to 4),
            Triple("MATHEMATICS", "Algebra", "Sequence & Series" to 4),
            Triple("MATHEMATICS", "Algebra", "Complex Numbers" to 5),
            Triple("MATHEMATICS", "Algebra", "Permutations, Combinations & Binomial" to 6),
            Triple("MATHEMATICS", "Algebra", "Matrices & Determinants" to 5),
            Triple("MATHEMATICS", "Algebra", "Probability & Statistics" to 5),
            Triple("MATHEMATICS", "Trigonometry", "Trigonometric Functions & Equations" to 5),
            Triple("MATHEMATICS", "Trigonometry", "Inverse Trigonometric Functions" to 4),
            Triple("MATHEMATICS", "Coordinate Geometry", "Straight Lines & Pair of Lines" to 5),
            Triple("MATHEMATICS", "Coordinate Geometry", "Circles" to 5),
            Triple("MATHEMATICS", "Coordinate Geometry", "Conic Sections (Parabola, Ellipse, Hyperbola)" to 6),
            Triple("MATHEMATICS", "Calculus", "Functions, Limits, Continuity & Differentiability" to 6),
            Triple("MATHEMATICS", "Calculus", "Application of Derivatives" to 5),
            Triple("MATHEMATICS", "Calculus", "Indefinite & Definite Integration" to 6),
            Triple("MATHEMATICS", "Calculus", "Area Under Curves & Differential Equations" to 5),
            Triple("MATHEMATICS", "Vectors & 3D", "Vectors & 3D Geometry" to 6),
        )
        return entries.map { (subject, unit, nameAndTopics) ->
            SyllabusChapterEntity(
                userId = userId,
                subject = subject,
                unitName = unit,
                chapterName = nameAndTopics.first,
                totalTopics = nameAndTopics.second,
                completedTopics = 0,
                status = "NOT_STARTED",
            )
        }
    }
}
