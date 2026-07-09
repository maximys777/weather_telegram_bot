package com.maximys777.weather_bot.weather.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CityRequest(
        @NotBlank
        String cityName
) {
}
