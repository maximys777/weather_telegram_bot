package com.maximys777.weather_bot.weather.dto.response;

import java.util.List;

public record Forecast(
        List<ForecastDay> forecastday
) {
}
