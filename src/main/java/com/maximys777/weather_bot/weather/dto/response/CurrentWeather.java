package com.maximys777.weather_bot.weather.dto.response;

public record CurrentWeather(
        String last_updated,
        Double temp_c,
        Condition condition,
        Double feelslike_c,
        Double chance_of_rain
) {
}