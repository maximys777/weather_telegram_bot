package com.maximys777.weather_bot.notification.service;

import com.maximys777.weather_bot.telegram.service.BotService;
import com.maximys777.weather_bot.user.entity.CityEntity;
import com.maximys777.weather_bot.user.entity.UserEntity;
import com.maximys777.weather_bot.user.repository.UserRepository;
import com.maximys777.weather_bot.weather.dto.response.CurrentWeather;
import com.maximys777.weather_bot.weather.dto.response.DayForecast;
import com.maximys777.weather_bot.weather.dto.response.Location;
import com.maximys777.weather_bot.weather.dto.response.WeatherData;
import com.maximys777.weather_bot.weather.service.WeatherService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final UserRepository userRepository;
    private final WeatherService weatherService;
    private final BotService botService;

    @Scheduled(cron = "0 * * * * *")
    public void sendDailyForecast() {
        LocalTime now = LocalTime.now(ZoneId.of("Europe/Kiev")).withSecond(0).withNano(0);

        List<UserEntity> users = userRepository.findUserByIsActiveAndNotificationTime(true, now);

        for (UserEntity user : users) {

            if (user.getCities().isEmpty()) {
                continue;
            }

            for (CityEntity city : user.getCities()) {
                try {
                    WeatherData weatherData = weatherService.getWeatherData(city.getCityName());

                    Location location = weatherData.location();
                    CurrentWeather current = weatherData.current();
                    DayForecast forecast = weatherData.forecast().forecastday().getFirst().day();

                    String weatherReport = String.format(
                            """
                                    🌍 Погода: %s, %s
                                    🕒 Местное время: %s
                                    
                                    🌤 Сейчас: %s
                                    🌡 Температура: %.1f°C (Ощущается как %.1f°C)
                                    
                                    📊 Прогноз на день:
                                    📉 Минимум: %.1f°C
                                    📈 Максимум: %.1f°C
                                    """,
                            location.name(), location.country(),
                            location.localtime(),
                            current.condition().text(),
                            current.temp_c(), current.feelslike_c(),
                            forecast.mintemp_c(),
                            forecast.maxtemp_c()
                    );
                    System.out.println("Погода для пользователя " + user.getUserName() + " запросилась автоматически");
                    botService.sendTextMessage(new SendMessage(String.valueOf(user.getChatId()), weatherReport));
                } catch (Exception e) {
                    botService.sendTextMessage(new SendMessage(String.valueOf(user.getChatId()), "❌ Не удалось получить погоду для города: " + city.getCityName()));
                    System.out.println(e.getMessage());
                }
            }
        }
    }
}
