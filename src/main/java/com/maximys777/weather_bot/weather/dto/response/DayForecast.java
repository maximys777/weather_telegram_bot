package com.maximys777.weather_bot.weather.dto.response;

public record DayForecast(
        Double maxtemp_c,
        Double mintemp_c,
        Double avgtemp_c,
        Condition condition
) {
}