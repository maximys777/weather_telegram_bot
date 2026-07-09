package com.maximys777.weather_bot.weather.dto.response;

public record ForecastDay(
        String date,
        DayForecast day
) {
}