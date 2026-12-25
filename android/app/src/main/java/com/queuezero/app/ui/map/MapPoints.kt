package com.queuezero.app.ui.map

/** Where an office is currently drawn on the screen, in pixels. */
data class ScreenPoint(val locationId: Long, val x: Float, val y: Float)

/** The office closest to a tap, or null when nothing is within reach of a finger. */
fun nearestLocation(points: List<ScreenPoint>, x: Float, y: Float, reach: Float): Long? =
    points
        .map { it.locationId to squared(it.x - x) + squared(it.y - y) }
        .filter { (_, distance) -> distance <= squared(reach) }
        .minByOrNull { (_, distance) -> distance }
        ?.first

private fun squared(value: Float) = value * value
