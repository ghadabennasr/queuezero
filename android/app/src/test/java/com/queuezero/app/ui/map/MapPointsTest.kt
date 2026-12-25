package com.queuezero.app.ui.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapPointsTest {

    private val points = listOf(ScreenPoint(1, 100f, 100f), ScreenPoint(2, 130f, 100f))

    @Test
    fun picksTheClosestOfTwoNeighbours() {
        assertEquals(1L, nearestLocation(points, 110f, 100f, reach = 50f))
        assertEquals(2L, nearestLocation(points, 120f, 100f, reach = 50f))
    }

    @Test
    fun aTapFarFromEveryOfficeSelectsNothing() {
        assertNull(nearestLocation(points, 100f, 400f, reach = 50f))
        assertNull(nearestLocation(emptyList(), 0f, 0f, reach = 50f))
    }
}
