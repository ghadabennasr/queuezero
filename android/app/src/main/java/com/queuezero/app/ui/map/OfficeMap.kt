package com.queuezero.app.ui.map

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.queuezero.app.data.remote.LocationSummaryDto
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** OpenFreeMap: free OpenStreetMap maps, without an account or a key. */
private const val MAP_STYLE = "https://tiles.openfreemap.org/styles/liberty"
private const val OFFICES = "offices"

/** A map with one dot per office. [onSelect] receives null after a tap on an empty place. */
@Composable
fun OfficeMap(
    locations: List<LocationSummaryDto>,
    onSelect: (Long?) -> Unit,
    onLoadFailed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val dotColor = MaterialTheme.colorScheme.primary.toArgb()
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnLoadFailed by rememberUpdatedState(onLoadFailed)

    val mapView = remember(locations) {
        createMapView(context).apply {
            addOnDidFailLoadingMapListener { currentOnLoadFailed() }
            getMapAsync { map ->
                map.showAll(locations, paddingPx = with(density) { 56.dp.roundToPx() })
                map.setStyle(Style.Builder().fromUri(MAP_STYLE)) { style ->
                    style.addOffices(locations, dotColor)
                }
                map.addOnMapClickListener { tap ->
                    val finger = map.projection.toScreenLocation(tap)
                    val points = locations.map {
                        val point = map.projection.toScreenLocation(LatLng(it.latitude, it.longitude))
                        ScreenPoint(it.id, point.x, point.y)
                    }
                    val reach = with(density) { 32.dp.toPx() }
                    currentOnSelect(nearestLocation(points, finger.x, finger.y, reach))
                    true
                }
            }
        }
    }

    FollowLifecycle(mapView)
    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun createMapView(context: Context): MapView {
    MapLibre.getInstance(context)
    // Texture mode lets the map scroll and fade together with the rest of the Compose screen.
    return MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true))
}

private fun MapLibreMap.showAll(locations: List<LocationSummaryDto>, paddingPx: Int) {
    val points = locations.map { LatLng(it.latitude, it.longitude) }.distinct()
    when (points.size) {
        0 -> Unit
        1 -> moveCamera(CameraUpdateFactory.newLatLngZoom(points.first(), 12.0))
        else -> moveCamera(
            CameraUpdateFactory.newLatLngBounds(
                LatLngBounds.Builder().includes(points).build(), paddingPx
            )
        )
    }
}

private fun Style.addOffices(locations: List<LocationSummaryDto>, dotColor: Int) {
    val features = locations.map { location ->
        Feature.fromGeometry(Point.fromLngLat(location.longitude, location.latitude)).apply {
            addStringProperty("name", location.name)
        }
    }
    addSource(GeoJsonSource(OFFICES, FeatureCollection.fromFeatures(features)))
    addLayer(
        CircleLayer("$OFFICES-dots", OFFICES).withProperties(
            PropertyFactory.circleColor(dotColor),
            PropertyFactory.circleRadius(9f),
            PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),
            PropertyFactory.circleStrokeWidth(2f)
        )
    )
    // Names that would overlap stay hidden until the user zooms in.
    addLayer(
        SymbolLayer("$OFFICES-names", OFFICES).withProperties(
            PropertyFactory.textField(Expression.get("name")),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(12f),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
            PropertyFactory.textOffset(arrayOf(0f, 1f)),
            PropertyFactory.textColor(android.graphics.Color.BLACK),
            PropertyFactory.textHaloColor(android.graphics.Color.WHITE),
            PropertyFactory.textHaloWidth(1.5f)
        )
    )
}

/** The map needs to know when the screen starts, pauses and closes, or it would keep running. */
@Composable
private fun FollowLifecycle(mapView: MapView) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        var started = false
        var resumed = false
        fun pause() {
            if (resumed) mapView.onPause()
            resumed = false
        }
        fun stop() {
            pause()
            if (started) mapView.onStop()
            started = false
        }
        mapView.onCreate(null)
        // Adding the observer immediately replays the events that already happened.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> { mapView.onStart(); started = true }
                Lifecycle.Event.ON_RESUME -> { mapView.onResume(); resumed = true }
                Lifecycle.Event.ON_PAUSE -> pause()
                Lifecycle.Event.ON_STOP -> stop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            stop()
            mapView.onDestroy()
        }
    }
}
