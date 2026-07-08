package com.maximys777.weather_bot.weather.dto.response;

public record Location(
        String name,
        String country,
        String localtime
) {
}