package com.makoallc.whereonearth.log

import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins the log line format — the file is read by humans under time pressure. */
class AppLoggerTest {

    @Test
    fun `line carries timestamp thread tag and message`() {
        val line = AppLogger.formatLine(
            timeMillis = 0L,
            threadName = "main",
            tag = "Game",
            message = "round started",
        )
        assertTrue(line.contains("[main]"))
        assertTrue(line.contains("Game: round started"))
        // Epoch in UTC or local time: just require the date-time shape.
        assertTrue(line.matches(Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}\.\d{3} .*""")))
    }
}
