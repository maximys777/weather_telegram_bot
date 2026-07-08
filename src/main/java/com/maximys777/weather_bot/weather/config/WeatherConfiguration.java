package com.maximys777.weather_bot.weather.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Configuration
public class WeatherConfiguration {

    private final String apiToken;

    public WeatherConfiguration(@Value("${weather.secret.token}") String apiToken) {
        this.apiToken = apiToken;
    }

    @Bean
    public WebClient weatherWebClient() {
        return WebClient.builder()
                .baseUrl("http://api.weatherapi.com/v1")
                .filter((request, next) -> {
                    URI modifiedUri = UriComponentsBuilder.fromUri(request.url())
                            .queryParam("key", apiToken)
                            .build(true)
                            .toUri();

                    ClientRequest modifiedRequest = ClientRequest.from(request)
                            .url(modifiedUri)
                            .build();

                    return next.exchange(modifiedRequest);
                })
                .build();
    }
}
