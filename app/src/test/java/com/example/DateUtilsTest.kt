package com.example

import com.example.data.local.JeeSyllabusCatalog
import com.example.ui.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilsTest {

    @Test
    fun formatSecondsTimer_formatsMinutesAndHours() {
        assertEquals("00:00", DateUtils.formatSecondsTimer(0))
        assertEquals("05:09", DateUtils.formatSecondsTimer(309))
        assertEquals("01:02:03", DateUtils.formatSecondsTimer(3723))
    }

    @Test
    fun parseAndRoundTripIsoDate_isStable() {
        val epochDay = DateUtils.parseIsoDateToEpochDay("2027-01-22")
        assertNotNull(epochDay)
        assertEquals("2027-01-22", DateUtils.epochDayToIso(epochDay!!))
        assertNull(DateUtils.parseIsoDateToEpochDay("2027-13-45"))
    }

    @Test
    fun monthGridDays_isMultipleOfSeven() {
        val grid = DateUtils.monthGridDays(DateUtils.todayEpochDay())
        assertTrue(grid.isNotEmpty())
        assertEquals(0, grid.size % 7)
    }

    @Test
    fun syllabusCatalog_containsAllThreeSubjectsUnstarted() {
        val chapters = JeeSyllabusCatalog.buildInitialChapters("u1")
        assertTrue(chapters.any { it.subject == "PHYSICS" })
        assertTrue(chapters.any { it.subject == "CHEMISTRY" })
        assertTrue(chapters.any { it.subject == "MATHEMATICS" })
        assertTrue(chapters.all { it.completedTopics == 0 && it.status == "NOT_STARTED" && it.userId == "u1" })
    }
}
