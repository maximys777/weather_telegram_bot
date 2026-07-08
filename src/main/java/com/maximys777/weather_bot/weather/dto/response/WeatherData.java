package com.maximys777.weather_bot.weather.dto.response;

public record WeatherData(
        Location location,
        CurrentWeather current,
        ForecastDay forecast
) {
}