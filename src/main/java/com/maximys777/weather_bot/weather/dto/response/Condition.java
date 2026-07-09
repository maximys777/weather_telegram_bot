package com.maximys777.weather_bot.weather.dto.response;

public record Condition(
        String text,
        String icon,
        String code
) {
}