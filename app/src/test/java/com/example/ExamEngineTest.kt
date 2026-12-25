package com.example

import com.example.data.exam.ExamBlueprintCatalog
import com.example.data.exam.ExamImprovementEngine
import com.example.data.exam.ExamScoringAndSelectionEngine
import com.example.data.exam.OfficialSyllabusCatalog
import com.example.data.exam.OriginalQuestionBank
import com.example.data.local.ExamAnswerEntity
import com.example.data.local.ExamQuestionAnswerEntity
import com.example.data.local.ExamQuestionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExamEngineTest {

    @Test
    fun jeeMain2027Syllabus_containsAll54OfficialUnits() {
        val main = OfficialSyllabusCatalog.buildJeeMainChapters()
        assertEquals(20, main.count { it.subject == "PHYSICS" })
        assertEquals(20, main.count { it.subject == "CHEMISTRY" })
        assertEquals(14, main.count { it.subject == "MATHEMATICS" })
        assertEquals(54, main.size)

        val adv = OfficialSyllabusCatalog.buildJeeAdvancedChapters()
        assertTrue(adv.any { it.subject == "PHYSICS" })
        assertTrue(adv.any { it.subject == "CHEMISTRY" })
        assertTrue(adv.any { it.subject == "MATHEMATICS" })
    }

    @Test
    fun jeeMainBlueprint_fullIs75QuestionsAndSingleSubjectIs25With20McqPlus5Numerical() {
        val full = ExamBlueprintCatalog.buildJeeMainSectionsForSubjects(listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS"))
        assertEquals(75, full.sumOf { it.questionCount })
        assertEquals(3, full.count { it.format == "SINGLE_CORRECT" && it.questionCount == 20 })
        assertEquals(3, full.count { it.format == "NUMERICAL" && it.questionCount == 5 })

        val phyOnly = ExamBlueprintCatalog.buildJeeMainSectionsForSubjects(listOf("PHYSICS"))
        assertEquals(25, phyOnly.sumOf { it.questionCount })
        assertEquals(20, phyOnly.first { it.format == "SINGLE_CORRECT" }.questionCount)
        assertEquals(5, phyOnly.first { it.format == "NUMERICAL" }.questionCount)
    }

    @Test
    fun jeeMainScoring_appliesPlus4Minus1And0Correctly() {
        val bundles = OriginalQuestionBank.buildSeedBundles()
        val mcq = bundles.first { it.question.id == "orig_phy_01" } // Correct = B, +4/-1
        assertEquals(4f, ExamScoringAndSelectionEngine.gradeQuestion(mcq.question, mcq.answer, "B").marksAwarded)
        assertEquals(-1f, ExamScoringAndSelectionEngine.gradeQuestion(mcq.question, mcq.answer, "A").marksAwarded)
        assertEquals(0f, ExamScoringAndSelectionEngine.gradeQuestion(mcq.question, mcq.answer, "").marksAwarded)

        val num = bundles.first { it.question.id == "orig_phy_03" } // Correct = 12
        assertEquals(4f, ExamScoringAndSelectionEngine.gradeQuestion(num.question, num.answer, "12").marksAwarded)
        assertEquals(-1f, ExamScoringAndSelectionEngine.gradeQuestion(num.question, num.answer, "11").marksAwarded)
    }

    @Test
    fun jeeAdvancedScoring_supportsMultiCorrectPartialAndMatchingAndNumerical() {
        val bundles = OriginalQuestionBank.buildSeedBundles()
        val multi = bundles.first { it.question.id == "orig_phy_08" } // Correct = A,B,C (+4/-2/+1 partial)
        val full = ExamScoringAndSelectionEngine.gradeQuestion(multi.question, multi.answer, "A,B,C")
        assertTrue(full.isCorrect == true)
        assertEquals(4f, full.marksAwarded)

        val partial = ExamScoringAndSelectionEngine.gradeQuestion(multi.question, multi.answer, "A,C")
        assertTrue(partial.isPartial)
        assertEquals(2f, partial.marksAwarded)

        val wrong = ExamScoringAndSelectionEngine.gradeQuestion(multi.question, multi.answer, "A,D")
        assertFalse(wrong.isPartial)
        assertEquals(-2f, wrong.marksAwarded)

        val match = bundles.first { it.question.id == "orig_phy_12" } // A-2,B-1,C-4,D-3 (+3/-1)
        assertEquals(3f, ExamScoringAndSelectionEngine.gradeQuestion(match.question, match.answer, "A-2,B-1,C-4,D-3").marksAwarded)
        assertEquals(-1f, ExamScoringAndSelectionEngine.gradeQuestion(match.question, match.answer, "A-1,B-2,C-4,D-3").marksAwarded)
    }

    @Test
    fun selectionEngine_neverSelectsUnselectedChaptersOrDuplicates() {
        val bundles = OriginalQuestionBank.buildSeedBundles()
        val questions = bundles.map { it.question }
        val ansIds = bundles.map { it.answer.questionId }.toSet()
        val sections = ExamBlueprintCatalog.buildJeeMainSectionsForSubjects(listOf("PHYSICS"))

        val assembled = ExamScoringAndSelectionEngine.assembleTest(
            examType = "JEE_MAIN",
            mode = "CHAPTER_WISE",
            selectedSubjects = listOf("PHYSICS"),
            selectedChapterIds = setOf("jee_main_phy_u2"),
            useAllChaptersForSelectedSubjects = false,
            sections = sections,
            availableVerifiedQuestions = questions,
            recentlyUsedQuestionIds = emptySet(),
            verifiedAnswerQuestionIds = ansIds,
        )
        assertTrue(assembled.questions.isNotEmpty())
        assertTrue(assembled.questions.all { it.chapterId == "jee_main_phy_u2" && it.subject == "PHYSICS" })
        assertEquals(assembled.questions.size, assembled.questions.map { it.id }.toSet().size)
    }

    @Test
    fun tamperResistantTimer_ignoresBackwardsClockChange() {
        val remaining = ExamScoringAndSelectionEngine.computeRemainingSeconds(
            durationSeconds = 3600L,
            accumulatedElapsedSec = 600L,
            anchorRealtimeMs = 10_000L,
            nowRealtimeMs = 310_000L, // +300s monotonic elapsed => 900s used => 2700s remaining
            deadlineWallMs = 999_999_999L, // User rolled wall clock backwards
            nowWallMs = 1_000L,
        )
        assertEquals(2700L, remaining)

        val expiredByDeadline = ExamScoringAndSelectionEngine.computeRemainingSeconds(
            durationSeconds = 3600L,
            accumulatedElapsedSec = 0L,
            anchorRealtimeMs = 0L,
            nowRealtimeMs = 0L,
            deadlineWallMs = 1_000L,
            nowWallMs = 5_000L,
        )
        assertEquals(0L, expiredByDeadline)
    }

    @Test
    fun improvementEngine_emptyHistoryReportsNotEnoughDataHonestly() {
        val summary = ExamImprovementEngine.compute(emptyList(), emptyList())
        assertFalse(summary.hasEnoughData)
        assertEquals(0, summary.totalTestsTaken)
        assertEquals(null, summary.scoreDeltaPct)
    }

    @Test
    fun questionBank_hasZeroUnlicensedPyqsAndUniqueIds() {
        val bundles = OriginalQuestionBank.buildSeedBundles()
        assertEquals(90, bundles.size)
        assertEquals(90, bundles.map { it.question.id }.toSet().size)
        assertTrue(bundles.all { it.question.contentKind == "ORIGINAL_PRACTICE" })
        assertTrue(bundles.none { it.question.contentKind == "LICENSED_PYQ" })
        val sources = OriginalQuestionBank.buildOfficialPyqSources()
        assertTrue(sources.all { it.officialUrl.startsWith("https://") })
    }

    @Test
    fun realBankCoverage_has27VerifiedPerSubjectForMainAndUnlocks75QuestionMock() {
        val bundles = OriginalQuestionBank.buildSeedBundles()
        val questions = bundles.map { it.question }
        val ansIds = bundles.map { it.answer.questionId }.toSet()
        val coverage = ExamScoringAndSelectionEngine.computeCoverage(questions, ansIds)

        assertEquals(90, coverage.totalValid)
        assertEquals(90, coverage.originalPracticeCount)
        assertEquals(0, coverage.officialPyqCount)
        assertEquals(81, coverage.mainCompatibleValid) // 27 Physics + 27 Chemistry + 27 Mathematics
        listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS").forEach { subj ->
            assertEquals(27, questions.count { (it.examType == "BOTH" || it.examType == "JEE_MAIN") && it.subject == subj })
        }
        assertEquals(75, coverage.mainTotalAvailable)
        assertTrue(coverage.isMainFullMockReady)
        assertTrue(coverage.isMainSubjectReady.values.all { it })

        val sections = ExamBlueprintCatalog.buildJeeMainSectionsForSubjects(listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS"))
        val assembled = ExamScoringAndSelectionEngine.assembleTest(
            examType = "JEE_MAIN",
            mode = "FULL_MOCK",
            selectedSubjects = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS"),
            selectedChapterIds = emptySet(),
            useAllChaptersForSelectedSubjects = true,
            sections = sections,
            availableVerifiedQuestions = questions,
            recentlyUsedQuestionIds = emptySet(),
            verifiedAnswerQuestionIds = ansIds,
        )
        assertEquals(75, assembled.questions.size)
        assertEquals(75, assembled.questions.map { it.id }.toSet().size)
        assertFalse(assembled.isShortageAdjusted)
        assertTrue(assembled.isOfficialFullSimulation)
    }

    @Test
    fun synthetic75QuestionFixture_assemblesExactMainPaper1Blueprint() {
        // TEST-ONLY fixture verifying the assembly engine handles exact 75-Q (3 x [20 MCQ + 5 Num]) cleanly
        val subjects = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS")
        val fixtureQuestions = mutableListOf<ExamQuestionEntity>()
        val fixtureAnswerIds = mutableSetOf<String>()
        val sampleOpts = "[{\"key\":\"A\",\"text\":\"1\"},{\"key\":\"B\",\"text\":\"2\"},{\"key\":\"C\",\"text\":\"3\"},{\"key\":\"D\",\"text\":\"4\"}]"

        subjects.forEach { subj ->
            (1..20).forEach { i ->
                val id = "test_${subj}_mcq_$i"
                fixtureQuestions.add(
                    ExamQuestionEntity(
                        id = id,
                        syllabusVersionId = OfficialSyllabusCatalog.JEE_MAIN_VERSION_ID,
                        examType = "JEE_MAIN",
                        subject = subj,
                        internalClassLevel = "CLASS_11",
                        chapterId = "ch_$subj",
                        chapterName = "Fixture Chapter",
                        topicName = "Fixture Topic",
                        difficulty = "MEDIUM",
                        format = "SINGLE_CORRECT",
                        statement = "Test fixture MCQ $i for $subj",
                        optionsJson = sampleOpts,
                        verificationStatus = "VERIFIED",
                        isPublished = true,
                    ),
                )
                fixtureAnswerIds.add(id)
            }
            (1..5).forEach { i ->
                val id = "test_${subj}_num_$i"
                fixtureQuestions.add(
                    ExamQuestionEntity(
                        id = id,
                        syllabusVersionId = OfficialSyllabusCatalog.JEE_MAIN_VERSION_ID,
                        examType = "JEE_MAIN",
                        subject = subj,
                        internalClassLevel = "CLASS_12",
                        chapterId = "ch_$subj",
                        chapterName = "Fixture Chapter",
                        topicName = "Fixture Topic",
                        difficulty = "MEDIUM",
                        format = "NUMERICAL",
                        statement = "Test fixture numerical $i for $subj",
                        verificationStatus = "VERIFIED",
                        isPublished = true,
                    ),
                )
                fixtureAnswerIds.add(id)
            }
        }

        val coverage = ExamScoringAndSelectionEngine.computeCoverage(fixtureQuestions, fixtureAnswerIds)
        assertTrue(coverage.isMainFullMockReady)
        assertEquals(75, coverage.mainTotalAvailable)

        val sections = ExamBlueprintCatalog.buildJeeMainSectionsForSubjects(subjects)
        val assembled = ExamScoringAndSelectionEngine.assembleTest(
            examType = "JEE_MAIN",
            mode = "FULL_MOCK",
            selectedSubjects = subjects,
            selectedChapterIds = emptySet(),
            useAllChaptersForSelectedSubjects = true,
            sections = sections,
            availableVerifiedQuestions = fixtureQuestions,
            recentlyUsedQuestionIds = emptySet(),
            verifiedAnswerQuestionIds = fixtureAnswerIds,
        )
        assertEquals(75, assembled.questions.size)
        assertEquals(75, assembled.questions.map { it.id }.toSet().size)
        assertTrue(assembled.isOfficialFullSimulation)
        assertFalse(assembled.isShortageAdjusted)
    }

    @Test
    fun completenessValidator_rejectsBlankStemMissingKeyDraftAndEmptyOptions() {
        val valid = OriginalQuestionBank.buildSeedBundles().first().question
        assertTrue(ExamScoringAndSelectionEngine.validateQuestionCompleteness(valid, hasVerifiedAnswerKey = true))
        assertFalse(ExamScoringAndSelectionEngine.validateQuestionCompleteness(valid, hasVerifiedAnswerKey = false))
        assertFalse(ExamScoringAndSelectionEngine.validateQuestionCompleteness(valid.copy(statement = "   "), true))
        assertFalse(ExamScoringAndSelectionEngine.validateQuestionCompleteness(valid.copy(verificationStatus = "DRAFT"), true))
        assertFalse(ExamScoringAndSelectionEngine.validateQuestionCompleteness(valid.copy(contentErrorFlag = true), true))
        assertFalse(ExamScoringAndSelectionEngine.validateQuestionCompleteness(valid.copy(optionsJson = "[]"), true))
    }

    @Test
    fun metadataHeader_neverInventsMissingPyqMetadata() {
        val original = OriginalQuestionBank.buildSeedBundles().first().question
        assertEquals("ORIGINAL PRACTICE · ASPIRRA VERIFIED", ExamScoringAndSelectionEngine.buildExamMetadataHeader(original))

        val pyq = original.copy(
            contentKind = "LICENSED_PYQ",
            examType = "JEE_MAIN",
            pyqYear = "2026",
            pyqSession = "Session 2",
            pyqDate = "04 April",
            pyqShift = "Shift 1",
        )
        assertEquals(
            "JEE MAIN 2026 · SESSION 2 · 04 APRIL · SHIFT 1",
            ExamScoringAndSelectionEngine.buildExamMetadataHeader(pyq),
        )
    }

    @Test
    fun mathRichTextSanitizer_stripsScriptsAndHtmlWhilePreservingMath() {
        val raw = "Find x<script>alert(1)</script> if <b>x^2</b> + \\frac{1}{2} = \\pi"
        val rendered = com.example.ui.screens.exam.formatMathRichText(raw).text
        assertFalse(rendered.contains("<script"))
        assertFalse(rendered.contains("alert(1)"))
        assertFalse(rendered.contains("<b>"))
        assertTrue(rendered.contains("π"))
        assertTrue(rendered.contains("x2"))
    }

    @Test
    fun diagramKeys_attachedToExpectedOriginalQuestions() {
        val byId = OriginalQuestionBank.buildSeedBundles().associateBy { it.question.id }
        assertEquals("projectile_45", byId["orig_phy_01"]?.question?.diagramVectorKey)
        assertEquals("block_friction", byId["orig_phy_02"]?.question?.diagramVectorKey)
        assertEquals("series_cap_6_3", byId["orig_phy_06"]?.question?.diagramVectorKey)
        assertEquals("parallel_resistors", byId["orig_phy_07"]?.question?.diagramVectorKey)
        assertEquals("convex_lens", byId["orig_phy_10"]?.question?.diagramVectorKey)
        assertEquals("bf3_planar", byId["orig_che_03"]?.question?.diagramVectorKey)
        assertEquals("circle_coord", byId["orig_mat_09"]?.question?.diagramVectorKey)
    }
}
