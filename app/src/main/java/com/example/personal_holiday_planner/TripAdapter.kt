package com.example.personal_holiday_planner

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.personal_holiday_planner.models.TripModel
import timber.log.Timber
import android.widget.ImageView
import android.net.Uri
import android.content.Intent
import com.example.personal_holiday_planner.services.WeatherService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TripAdapter(
    private var trips: List<TripModel>,
    private val listener: OnTripListener,
    private val scope: CoroutineScope
) : RecyclerView.Adapter<TripAdapter.TripViewHolder>() {

    class TripViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val destinationText: TextView =
            itemView.findViewById(R.id.destinationText)

        val budgetText: TextView =
            itemView.findViewById(R.id.budgetText)

        val dateText: TextView =
            itemView.findViewById(R.id.dateText)

        val tripImage: ImageView =
            itemView.findViewById(R.id.tripImage)

        val latitudeText: TextView =
            itemView.findViewById(R.id.latitudeText)

        val longitudeText: TextView =
            itemView.findViewById(R.id.longitudeText)

        val temperatureText: TextView =
            itemView.findViewById(R.id.tripTemperatureText)

        val weatherAttribution: TextView =
            itemView.findViewById(R.id.tripWeatherAttribution)

        var weatherJob: Job? = null
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): TripViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_trips, parent, false)

        return TripViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: TripViewHolder,
        position: Int
    ) {
        val trip = trips[position]

        holder.destinationText.text = trip.destination

        holder.budgetText.text = "Budget: €${trip.budget}"

        holder.latitudeText.text = "Latitude: ${trip.latitude}"

        holder.longitudeText.text = "Longitude: ${trip.longitude}"

        loadWeather(holder, trip)

        Timber.d(
            "Displaying coordinates for trip id=${trip.id}"
        )

        holder.dateText.text =
            "${trip.startDate} - ${trip.endDate}"

        val imageUri = trip.imageUri?.let {
            Uri.parse(it)
        }

        if (imageUri != null) {

            holder.tripImage.setImageURI(imageUri)

        } else {

            holder.tripImage.setImageResource(
                android.R.drawable.ic_menu_gallery
            )
        }

        holder.itemView.setOnClickListener {
            val currentPosition = holder.bindingAdapterPosition

            if (currentPosition != RecyclerView.NO_POSITION) {
                val selectedTrip = trips[currentPosition]

                Timber.d("Trip clicked: id=${selectedTrip.id}")

                listener.onTripClick(selectedTrip)
            }
        }

        holder.itemView.setOnLongClickListener {
            val currentPosition = holder.bindingAdapterPosition

            if (currentPosition != RecyclerView.NO_POSITION) {
                val selectedTrip = trips[currentPosition]

                Timber.d("Trip long clicked: id=${selectedTrip.id}")

                listener.onTripLongClick(selectedTrip)
            } else {
                false
            }
        }

        holder.weatherAttribution.setOnClickListener {

            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://open-meteo.com/")
            )
            holder.itemView.context.startActivity(intent)
        }
    }

    private fun loadWeather(
        holder: TripViewHolder,
        trip: TripModel
    ) {
        holder.weatherJob?.cancel()
        holder.temperatureText.setText(
            R.string.weather_loading
        )
        holder.weatherJob = scope.launch {
            val temperature = withContext(Dispatchers.IO) {
                WeatherService.getTemperature(
                    trip.latitude,
                    trip.longitude
                )
            }
            if (temperature != null && temperature.isFinite()) {

                holder.temperatureText.text =
                    holder.itemView.context.getString(
                        R.string.weather_temperature,
                        temperature
                    )
                Timber.d(
                    "Temperature displayed for ${trip.destination}: $temperature"
                )
            } else {
                holder.temperatureText.setText(
                    R.string.weather_unavailable
                )
            }
        }
    }

    override fun onViewRecycled(holder: TripViewHolder) {

        holder.weatherJob?.cancel()
        holder.weatherJob = null
        holder.temperatureText.setText(
            R.string.weather_loading
        )
        super.onViewRecycled(holder)
    }

    override fun getItemCount(): Int {
        return trips.size
    }

    fun updateTrips(newTrips: List<TripModel>) {
        trips = newTrips
        notifyDataSetChanged()

        Timber.d("Trip list refreshed: ${trips.size} trips")
    }
}