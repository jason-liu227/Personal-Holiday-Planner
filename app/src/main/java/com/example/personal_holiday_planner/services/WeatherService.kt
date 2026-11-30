package com.example.personal_holiday_planner.services

import com.example.personal_holiday_planner.models.WeatherModel
import com.google.gson.Gson
import timber.log.Timber
import java.net.HttpURLConnection
import java.net.URL

object WeatherService {

    private val gson = Gson()

    fun getTemperature(
        latitude: Double,
        longitude: Double
    ): Double? {

        val apiUrl = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude" +
                "&longitude=$longitude" +
                "&current=temperature_2m" +
                "&temperature_unit=celsius"

        var connection: HttpURLConnection? = null

        return try {
            connection = URL(apiUrl).openConnection()
                    as HttpURLConnection

            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {

                val json = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                val weather = gson.fromJson(
                    json,
                    WeatherModel::class.java
                )

                val temperature = weather?.current?.temperature
                Timber.d("Temperature retrieved: $temperature")
                temperature

            } else {

                Timber.w(
                    "Weather API error: ${connection.responseCode}"
                )
                null
            }
        } catch (e: Exception) {

            Timber.e(e, "Failed to retrieve weather data")
            null
        } finally {

            connection?.disconnect()
        }
    }
}