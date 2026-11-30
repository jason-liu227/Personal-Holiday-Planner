package com.example.personal_holiday_planner

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import timber.log.Timber
import android.widget.TextView
import android.net.Uri
import android.content.Intent
import androidx.lifecycle.lifecycleScope
import com.example.personal_holiday_planner.services.WeatherService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MapPickerActivity : AppCompatActivity() {

    private lateinit var map: MapView
    private var selectedPoint: GeoPoint? = null
    private var marker: Marker? = null

    private lateinit var temperatureText: TextView
    private var weatherJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Timber.d("MapPickerActivity opened")

        Configuration.getInstance().userAgentValue =
            "PersonalHolidayPlanner/1.0 ($packageName)"

        setContentView(R.layout.activity_map_picker)

        map = findViewById(R.id.map)
        temperatureText = findViewById(R.id.temperatureText)

        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)

        val lat = intent.getDoubleExtra("latitude", 52.245954)
        val lon = intent.getDoubleExtra("longitude", -7.139539)

        val start = GeoPoint(lat, lon)

        map.controller.setZoom(18.0)
        map.controller.setCenter(start)

        setSelectedPoint(start)
        showExistingMarkers()

        val receiver = object : MapEventsReceiver {

            override fun singleTapConfirmedHelper(
                point: GeoPoint
            ): Boolean {
                setSelectedPoint(point)
                return true
            }

            override fun longPressHelper(
                point: GeoPoint
            ): Boolean {
                setSelectedPoint(point)
                return true
            }
        }

        map.overlays.add(MapEventsOverlay(receiver))

        findViewById<Button>(R.id.confirmLocationButton)
            .setOnClickListener {

                val point = selectedPoint
                    ?: return@setOnClickListener

                val result = intent
                    .putExtra("latitude", point.latitude)
                    .putExtra("longitude", point.longitude)

                Timber.d("Location confirmed")

                setResult(Activity.RESULT_OK, result)
                finish()
            }

        findViewById<TextView>(R.id.weatherAttribution)
            .setOnClickListener {

                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://open-meteo.com/")
                )

                startActivity(intent)
            }
    }

    private fun loadWeather(point: GeoPoint) {

        weatherJob?.cancel()

        temperatureText.setText(R.string.weather_loading)

        weatherJob = lifecycleScope.launch {

            val temperature = withContext(Dispatchers.IO) {
                WeatherService.getTemperature(
                    point.latitude,
                    point.longitude
                )
            }

            if (temperature != null && temperature.isFinite()) {
                temperatureText.text = getString(
                    R.string.weather_temperature,
                    temperature
                )
                Timber.d("Temperature displayed: $temperature")

            } else {
                temperatureText.setText(
                    R.string.weather_unavailable
                )
                Timber.w("Temperature unavailable")
            }
        }
    }

    private fun setSelectedPoint(point: GeoPoint) {

        selectedPoint = point

        if (marker == null) {
            marker = Marker(map).apply {
                setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM
                )
            }

            map.overlays.add(marker)
        }

        marker?.position = point
        marker?.title = "Selected location"

        map.invalidate()

        Timber.d(
            "Location selected: ${point.latitude}, ${point.longitude}"
        )
        loadWeather(point)
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        map.onPause()
        super.onPause()
    }

    private fun showExistingMarkers() {

        val trips = AppData.bookedTrips.findAll()

        trips.forEach { trip ->

            val point = GeoPoint(
                trip.latitude,
                trip.longitude
            )

            val marker = Marker(map).apply {

                position = point
                title = trip.destination
                snippet = "Budget: €${trip.budget}"

                setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM
                )
            }

            map.overlays.add(marker)

            Timber.d("Marker added for trip id=${trip.id}")
        }

        map.invalidate()
    }
}
