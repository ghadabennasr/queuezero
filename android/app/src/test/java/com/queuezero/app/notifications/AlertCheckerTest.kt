package com.queuezero.app.notifications

import com.queuezero.app.FakeAlertApi
import com.queuezero.app.data.remote.NotificationDto
import com.queuezero.app.data.repository.AlertRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertCheckerTest {

    private val api = FakeAlertApi().apply {
        unread += NotificationDto(7, 1, "Short wait right now", "Office 1: about 3 min (simulated)")
    }
    private val shown = mutableListOf<Long>()
    private var allowed = true
    private val checker = AlertChecker(AlertRepository(api, Json), { allowed }, { shown += it.id })

    @Test
    fun anAlertIsShownOnlyOnce() = runTest {
        checker.check()
        checker.check()
        assertEquals(listOf(7L), shown)
    }

    @Test
    fun anAlertWaitsUntilNotificationsAreAllowed() = runTest {
        allowed = false
        checker.check()
        assertEquals(emptyList<Long>(), shown)

        allowed = true
        checker.check()
        assertEquals(listOf(7L), shown)
    }
}
