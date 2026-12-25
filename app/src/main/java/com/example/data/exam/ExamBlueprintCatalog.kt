package com.example.data.exam

import com.example.data.local.ExamBlueprintEntity
import org.json.JSONArray
import org.json.JSONObject

data class ExamSectionBlueprint(
    val sectionId: String,
    val subject: String, // PHYSICS, CHEMISTRY, MATHEMATICS
    val label: String, // "Section A", "Section B", etc.
    val format: String, // SINGLE_CORRECT, MULTIPLE_CORRECT, NUMERICAL, MATCHING
    val questionCount: Int,
    val positiveMarks: Float,
    val negativeMarks: Float,
    val partialMarkingRule: String = "NONE", // NONE, JEE_ADV_PLUS1_PER_CORRECT
    val unattemptedMarks: Float = 0f,
    val answerValidationRule: String = "EXACT", // EXACT, INTEGER, DECIMAL_TOL_0_01, DECIMAL_TOL_0_1
)

object ExamBlueprintCatalog {
    const val JEE_MAIN_2027_FULL_ID = "jee_main_2027_p1_full"
    const val JEE_ADV_2026_P1_ID = "jee_adv_2026_p1_sim"
    const val JEE_ADV_2026_P2_ID = "jee_adv_2026_p2_sim"
    const val JEE_ADV_2025_P1_ID = "jee_adv_2025_p1_sim"

    fun encodeSections(sections: List<ExamSectionBlueprint>): String = JSONArray().apply {
        sections.forEach { s ->
            put(JSONObject().apply {
                put("sectionId", s.sectionId)
                put("subject", s.subject)
                put("label", s.label)
                put("format", s.format)
                put("questionCount", s.questionCount)
                put("positiveMarks", s.positiveMarks.toDouble())
                put("negativeMarks", s.negativeMarks.toDouble())
                put("partialMarkingRule", s.partialMarkingRule)
                put("unattemptedMarks", s.unattemptedMarks.toDouble())
                put("answerValidationRule", s.answerValidationRule)
            })
        }
    }.toString()

    fun decodeSections(json: String): List<ExamSectionBlueprint> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ExamSectionBlueprint(
                sectionId = o.getString("sectionId"),
                subject = o.getString("subject"),
                label = o.getString("label"),
                format = o.getString("format"),
                questionCount = o.getInt("questionCount"),
                positiveMarks = o.getDouble("positiveMarks").toFloat(),
                negativeMarks = o.getDouble("negativeMarks").toFloat(),
                partialMarkingRule = o.optString("partialMarkingRule", "NONE"),
                unattemptedMarks = o.optDouble("unattemptedMarks", 0.0).toFloat(),
                answerValidationRule = o.optString("answerValidationRule", "EXACT"),
            )
        }
    }.getOrDefault(emptyList())

    /**
     * Builds the official JEE Main Paper 1 (2027) section structure for any selected subject subset:
     * Each selected subject ALWAYS has Section A (20 single-correct MCQ) + Section B (5 numerical).
     * 3 subjects = 75 Qs (300 marks, 180 min) | 1 subject = 25 Qs (100 marks, 60 min).
     */
    fun buildJeeMainSectionsForSubjects(subjects: List<String>): List<ExamSectionBlueprint> {
        val ordered = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS").filter { it in subjects }
        return ordered.flatMap { subj ->
            listOf(
                ExamSectionBlueprint(
                    sectionId = "${subj.lowercase()}_sec_a",
                    subject = subj,
                    label = "Section A · MCQ",
                    format = "SINGLE_CORRECT",
                    questionCount = 20,
                    positiveMarks = 4f,
                    negativeMarks = -1f,
                    partialMarkingRule = "NONE",
                    unattemptedMarks = 0f,
                    answerValidationRule = "EXACT",
                ),
                ExamSectionBlueprint(
                    sectionId = "${subj.lowercase()}_sec_b",
                    subject = subj,
                    label = "Section B · Numerical",
                    format = "NUMERICAL",
                    questionCount = 5,
                    positiveMarks = 4f,
                    negativeMarks = -1f,
                    partialMarkingRule = "NONE",
                    unattemptedMarks = 0f,
                    answerValidationRule = "INTEGER_OR_DECIMAL",
                ),
            )
        }
    }

    /**
     * Builds configurable JEE Advanced-style sections per subject for Paper 1 or Paper 2.
     * Variable question counts & partial marking rules reflect real multi-year Advanced variability.
     */
    fun buildJeeAdvancedSections(
        subjects: List<String>,
        paperNumber: Int,
        year: String = "2026",
    ): List<ExamSectionBlueprint> {
        val ordered = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS").filter { it in subjects }
        return ordered.flatMap { subj ->
            if (paperNumber == 1) {
                listOf(
                    ExamSectionBlueprint(
                        sectionId = "${subj.lowercase()}_p1_s1",
                        subject = subj,
                        label = "Sec 1 · Single Correct",
                        format = "SINGLE_CORRECT",
                        questionCount = if (year == "2025") 4 else 4,
                        positiveMarks = 3f,
                        negativeMarks = -1f,
                        partialMarkingRule = "NONE",
                    ),
                    ExamSectionBlueprint(
                        sectionId = "${subj.lowercase()}_p1_s2",
                        subject = subj,
                        label = "Sec 2 · Multi Correct",
                        format = "MULTIPLE_CORRECT",
                        questionCount = if (year == "2025") 3 else 4,
                        positiveMarks = 4f,
                        negativeMarks = -2f,
                        partialMarkingRule = "JEE_ADV_PLUS1_PER_CORRECT",
                    ),
                    ExamSectionBlueprint(
                        sectionId = "${subj.lowercase()}_p1_s3",
                        subject = subj,
                        label = "Sec 3 · Numerical",
                        format = "NUMERICAL",
                        questionCount = 6,
                        positiveMarks = 4f,
                        negativeMarks = 0f,
                        partialMarkingRule = "NONE",
                        answerValidationRule = "DECIMAL_TOL_0_01",
                    ),
                )
            } else {
                listOf(
                    ExamSectionBlueprint(
                        sectionId = "${subj.lowercase()}_p2_s1",
                        subject = subj,
                        label = "Sec 1 · Single Correct",
                        format = "SINGLE_CORRECT",
                        questionCount = 4,
                        positiveMarks = 3f,
                        negativeMarks = -1f,
                        partialMarkingRule = "NONE",
                    ),
                    ExamSectionBlueprint(
                        sectionId = "${subj.lowercase()}_p2_s2",
                        subject = subj,
                        label = "Sec 2 · Multi Correct",
                        format = "MULTIPLE_CORRECT",
                        questionCount = 4,
                        positiveMarks = 4f,
                        negativeMarks = -2f,
                        partialMarkingRule = "JEE_ADV_PLUS1_PER_CORRECT",
                    ),
                    ExamSectionBlueprint(
                        sectionId = "${subj.lowercase()}_p2_s3",
                        subject = subj,
                        label = "Sec 3 · Match List",
                        format = "MATCHING",
                        questionCount = 4,
                        positiveMarks = 3f,
                        negativeMarks = -1f,
                        partialMarkingRule = "NONE",
                    ),
                )
            }
        }
    }

    fun buildDefaultBlueprints(): List<ExamBlueprintEntity> = listOf(
        ExamBlueprintEntity(
            id = JEE_MAIN_2027_FULL_ID,
            examType = "JEE_MAIN",
            examYear = "2027",
            paperNumber = 1,
            title = "JEE Main 2027 Paper 1 (B.E./B.Tech.)",
            durationMinutes = 180,
            description = "75 Questions · 300 Marks · 3 Subjects × (20 Single-Correct MCQ + 5 Numerical). Marking: +4 Correct, -1 Incorrect, 0 Unattempted.",
            isOfficialPattern = true,
            sectionsJson = encodeSections(buildJeeMainSectionsForSubjects(listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS"))),
            syllabusVersionId = OfficialSyllabusCatalog.JEE_MAIN_VERSION_ID,
        ),
        ExamBlueprintEntity(
            id = JEE_ADV_2026_P1_ID,
            examType = "JEE_ADVANCED",
            examYear = "2026",
            paperNumber = 1,
            title = "JEE Advanced Paper 1 (Configurable 2026 Pattern)",
            durationMinutes = 180,
            description = "Compulsory Paper 1 simulation (180 min): Single-Correct (+3/-1), Multiple-Correct with Partial Marking (+4/-2/+1 partial), and Numerical (+4/0).",
            isOfficialPattern = false,
            sectionsJson = encodeSections(buildJeeAdvancedSections(listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS"), paperNumber = 1, year = "2026")),
            syllabusVersionId = OfficialSyllabusCatalog.JEE_ADV_VERSION_ID,
        ),
        ExamBlueprintEntity(
            id = JEE_ADV_2026_P2_ID,
            examType = "JEE_ADVANCED",
            examYear = "2026",
            paperNumber = 2,
            title = "JEE Advanced Paper 2 (Configurable 2026 Pattern)",
            durationMinutes = 180,
            description = "Compulsory Paper 2 simulation (180 min): Single-Correct (+3/-1), Multiple-Correct with Partial Marking (+4/-2/+1 partial), and Matching-Type (+3/-1).",
            isOfficialPattern = false,
            sectionsJson = encodeSections(buildJeeAdvancedSections(listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS"), paperNumber = 2, year = "2026")),
            syllabusVersionId = OfficialSyllabusCatalog.JEE_ADV_VERSION_ID,
        ),
        ExamBlueprintEntity(
            id = JEE_ADV_2025_P1_ID,
            examType = "JEE_ADVANCED",
            examYear = "2025",
            paperNumber = 1,
            title = "JEE Advanced Paper 1 (Alternate 2025 Variant)",
            durationMinutes = 180,
            description = "Demonstrates versioned multi-year Advanced blueprints with variable section question counts.",
            isOfficialPattern = false,
            sectionsJson = encodeSections(buildJeeAdvancedSections(listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS"), paperNumber = 1, year = "2025")),
            syllabusVersionId = OfficialSyllabusCatalog.JEE_ADV_VERSION_ID,
        ),
    )
}
