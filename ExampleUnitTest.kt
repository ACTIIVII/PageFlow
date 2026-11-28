package com.example

import com.example.data.DocumentExtractor
import com.example.model.ReadingStatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun splitSentences_splitsNormalAndLongSentences() {
        val text = "Salom dunyo! Bu ikkinchi gap. " + "soz ".repeat(70)
        val sentences = DocumentExtractor.splitSentences(text)
        assertTrue(sentences.size >= 4)
        assertEquals("Salom dunyo!", sentences[0])
        assertEquals("Bu ikkinchi gap.", sentences[1])
        assertTrue(sentences.all { it.length <= 220 })
    }

    @Test
    fun statsCalculator_computesLevelAndStreakCorrectly() {
        val days = mapOf(
            "2026-11-28" to 1800, // 30 min
            "2026-11-27" to 2400, // 40 min
            "2026-11-26" to 1800, // 30 min
        )
        val stats = ReadingStatsCalculator.compute(days, goalMinutes = 30, today = "2026-11-28")
        assertEquals(1800, stats.todaySeconds)
        assertEquals(100, stats.totalMinutes)
        // 1 + floor(sqrt(100/5)) = 1 + floor(sqrt(20)) = 5
        assertEquals(5, stats.level)
        assertEquals("10:00", ReadingStatsCalculator.formatClock(600))
    }
}
