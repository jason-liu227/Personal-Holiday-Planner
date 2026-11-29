package com.example.personal_holiday_planner

import com.example.personal_holiday_planner.models.TripModel
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.CopyrightOverlay
import android.widget.Button
import timber.log.Timber
import org.osmdroid.util.BoundingBox
import android.content.Intent

class MapListActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgPlace: ImageView
    private var selectedTrip: TripModel? = null
    private lateinit var editTripButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().userAgentValue =
            "PersonalHolidayPlanner ($packageName)"

        setContentView(R.layout.activity_map_list)

        // Initialise views
        mapView = findViewById(R.id.mapList)
        txtTitle = findViewById(R.id.mapTitleText)
        txtDescription = findViewById(R.id.mapDescText)
        imgPlace = findViewById(R.id.mapImageView)

        // Configure OpenStreetMap
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        editTripButton = findViewById(R.id.editTripButton)

        // Show map attribution
        mapView.overlays.add(CopyrightOverlay(this))

        loadMarkers()

        findViewById<Button>(R.id.returnButton).setOnClickListener {
            Timber.d("Returning from MapListActivity")
            finish()
        }
        // Edit Holiday button - ADD HERE
        editTripButton.setOnClickListener {

            selectedTrip?.let { trip ->
                val intent = Intent(
                    this,
                    AddEditActivity::class.java
                )
                intent.putExtra("id", trip.id)
                Timber.d("Editing holiday id=${trip.id}")

                startActivity(intent)
            }
        }
        Timber.d("MapListActivity opened")
    }

    private fun loadMarkers() {

        // Remove existing markers
        mapView.overlays.removeAll { it is Marker }

        // Reset selected holiday
        selectedTrip = null
        editTripButton.isEnabled = false

        // Reset holiday details
        txtTitle.text = "Select a holiday location"
        txtDescription.text = ""
        imgPlace.setImageDrawable(null)

        val trips = AppData.bookedTrips.findAll()
        if (trips.isEmpty()) {
            txtTitle.text = "No holidays planned"
            txtDescription.text = "Add a holiday to view it on the map."
            imgPlace.setImageDrawable(null)

            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(
                GeoPoint(52.245954, -7.139539)
            )
            Timber.d("No saved holidays to display")
            return
        }
        trips.forEach { trip ->
            val position = GeoPoint(
                trip.latitude,
                trip.longitude
            )
            val marker = Marker(mapView)

            marker.position = position
            marker.title = trip.destination
            marker.snippet = "Budget: €${trip.budget}"

            marker.setAnchor(
                Marker.ANCHOR_CENTER,
                Marker.ANCHOR_BOTTOM
            )

            // Handle marker selection
            marker.setOnMarkerClickListener { _, _ ->
                displayTrip(trip)
                // Return true to consume the click
                true
            }
            mapView.overlays.add(marker)
            Timber.d("Marker added for ${trip.destination}")
        }

        // Automatically zoom to show all holiday markers
        if (trips.size == 1) {
            val first = trips.first()
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(
                GeoPoint(first.latitude, first.longitude)
            )
        } else {
            val points = trips.map { trip ->
                GeoPoint(trip.latitude, trip.longitude)
            }
            val boundingBox = BoundingBox.fromGeoPoints(points)
            mapView.post {

                mapView.zoomToBoundingBox(
                    boundingBox,
                    false,
                    100
                )
                Timber.d("Map zoomed to show all holiday markers")
            }
        }
        mapView.invalidate()
    }

    private fun displayTrip(trip: TripModel) {

        selectedTrip = trip
        editTripButton.isEnabled = true

        txtTitle.text = trip.destination
        txtDescription.text =
            "Budget: €${trip.budget}\n" +
                    "Start Date: ${trip.startDate}\n" +
                    "End Date: ${trip.endDate}"

        if (trip.imageUri != null) {
            imgPlace.setImageURI(
                Uri.parse(trip.imageUri)
            )
        } else {
            imgPlace.setImageDrawable(null)
        }

        Timber.d("Selected holiday: ${trip.destination}")
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        mapView.onDetach()
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()

        mapView.tileProvider.clearTileCache()
        mapView.invalidate()
    }
}
