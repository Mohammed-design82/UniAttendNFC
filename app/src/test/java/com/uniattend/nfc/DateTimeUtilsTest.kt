package com.uniattend.nfc

import com.uniattend.nfc.util.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateTimeUtilsTest {
    @Test
    fun testLateDetection() {
        assertFalse(DateTimeUtils.isLate("08:30", 15, "08:40"))
        assertFalse(DateTimeUtils.isLate("08:30", 15, "08:45"))
        assertTrue(DateTimeUtils.isLate("08:30", 15, "08:46"))
    }

    @Test
    fun testStageLabels() {
        assertEquals("الثانية", DateTimeUtils.stageLabel(2, true))
        assertEquals("Stage 2", DateTimeUtils.stageLabel(2, false))
    }
}
