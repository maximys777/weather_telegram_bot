package com.maximys777.weather_bot.weather.service;

import com.maximys777.weather_bot.weather.dto.response.WeatherData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
public class WeatherService {
    private final WebClient weatherWebClient;

    public WeatherData getWeatherData(String location) {
        return weatherWebClient.get()
                .uri("/forecast.json?q={location}&lang=ru", location)
                .retrieve()
                .bodyToMono(WeatherData.class)
                .block();
    }
}
