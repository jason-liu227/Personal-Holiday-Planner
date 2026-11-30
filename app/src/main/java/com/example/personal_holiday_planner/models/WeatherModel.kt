package com.example.personal_holiday_planner.models

import com.google.gson.annotations.SerializedName

data class WeatherModel(
    val current: CurrentWeather? = null
)

data class CurrentWeather(
    @SerializedName("temperature_2m")
    val temperature: Double? = null
)