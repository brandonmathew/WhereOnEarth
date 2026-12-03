package com.makoallc.whereonearth.crash

import org.junit.Assert.assertTrue
import org.junit.Test

/** The report format is what a human reads when debugging — pin its shape. */
class CrashHandlerTest {

    @Test
    fun `report contains context and stack trace`() {
        val report = CrashHandler.formatReport(
            threadName = "main",
            throwable = IllegalStateException("boom"),
            appVersion = "0.1.0 (1)",
            deviceInfo = "Pixel, Android 15 (API 35)",
            timeMillis = 0L,
        )
        assertTrue(report.contains("App: 0.1.0 (1)"))
        assertTrue(report.contains("Thread: main"))
        assertTrue(report.contains("java.lang.IllegalStateException: boom"))
    }
}
