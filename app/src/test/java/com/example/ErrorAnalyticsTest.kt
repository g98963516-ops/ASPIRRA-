package com.example

import com.example.data.local.ErrorRecordEntity
import com.example.ui.screens.study.computeErrorAnalytics
import com.example.ui.theme.fontFamilyForText
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorAnalyticsTest {

    @Test
    fun computeErrorAnalytics_countsSubjectsCategoriesAndStatusesAccurately() {
        val today = DateUtils.todayEpochDay()
        val nowMs = DateUtils.epochDayToMillis(today)
        val yesterdayMs = DateUtils.epochDayToMillis(today - 1)

        val records = listOf(
            ErrorRecordEntity(
                subject = "PHYSICS",
                chapterName = "Rotational Motion",
                category = "CONCEPTUAL",
                summary = "Missed torque axis shift",
                revisionStatus = "OPEN",
                isResolved = false,
                repeatCount = 1,
                createdAt = nowMs,
            ),
            ErrorRecordEntity(
                subject = "PHYSICS",
                chapterName = "Rotational Motion",
                category = "REPEATED",
                summary = "Sign error in angular momentum",
                revisionStatus = "REVIEWED",
                isResolved = false,
                repeatCount = 3,
                createdAt = yesterdayMs,
            ),
            ErrorRecordEntity(
                subject = "CHEMISTRY",
                chapterName = "Electrochemistry",
                category = "CALCULATION",
                summary = "Unit mismatch in Nernst",
                revisionStatus = "RESOLVED",
                isResolved = true,
                repeatCount = 1,
                createdAt = nowMs,
            ),
            ErrorRecordEntity(
                subject = "MATHEMATICS",
                chapterName = "Definite Integration",
                category = "SILLY",
                summary = "Forgot lower limit",
                revisionStatus = "OPEN",
                isResolved = false,
                repeatCount = 1,
                createdAt = nowMs,
            ),
        )

        val analytics = computeErrorAnalytics(records, today)
        assertEquals(4, analytics.totalCount)
        assertEquals(2, analytics.openCount)
        assertEquals(1, analytics.reviewedCount)
        assertEquals(1, analytics.resolvedCount)
        assertEquals(2, analytics.bySubject["PHYSICS"])
        assertEquals(1, analytics.bySubject["CHEMISTRY"])
        assertEquals(1, analytics.bySubject["MATHEMATICS"])
        assertEquals(6, analytics.totalOccurrences)
        assertEquals(1, analytics.repeatedRecords.size)
        assertEquals("PHYSICS::Rotational Motion", analytics.topChapters.first().first)
        assertEquals(2, analytics.topChapters.first().second)
        assertEquals(7, analytics.weeklyCounts.size)
        assertEquals(3, analytics.weeklyCounts.last().second)
    }

    @Test
    fun computeErrorAnalytics_emptyListReturnsZeroes() {
        val analytics = computeErrorAnalytics(emptyList())
        assertEquals(0, analytics.totalCount)
        assertEquals(0, analytics.openCount)
        assertEquals(0, analytics.resolvedCount)
        assertTrue(analytics.topChapters.isEmpty())
        assertTrue(analytics.repeatedRecords.isEmpty())
    }

    @Test
    fun fontFamilyForText_detectsHindiDevanagariFallback() {
        assertEquals(InterFontFamily, fontFamilyForText("Rotational Motion DPP-4"))
        assertEquals(DevanagariFontFamily, fontFamilyForText("घूर्णन गति सूत्र"))
        assertEquals(DevanagariFontFamily, fontFamilyForText("Torque = बल आघूर्ण"))
    }
}
