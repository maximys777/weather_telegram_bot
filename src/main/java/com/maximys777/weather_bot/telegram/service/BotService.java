package com.maximys777.weather_bot.telegram.service;

import com.maximys777.weather_bot.weather.dto.response.WeatherData;
import com.maximys777.weather_bot.weather.service.WeatherService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
public class BotService extends TelegramLongPollingBot {

    private final String botUserName;
    private final WeatherService weatherService;

    public BotService(TelegramBotsApi botsApi,
                      @Value("${telegram.bot.username}") String botUserName,
                      @Value("${telegram.secret.token}") String botToken, WeatherService weatherService) throws TelegramApiException {
        super(botToken);
        this.botUserName = botUserName;
        this.weatherService = weatherService;

        botsApi.registerBot(this);
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String incomingMessage = update.getMessage().getText();
            long chatId = update.getMessage().getChatId();

            WeatherData data = weatherService.getWeatherData(incomingMessage);
            System.out.println(data);
            sendTextMessage(chatId, data.toString());
        }
    }

    private void sendTextMessage(long chatId, String responseText) {
        SendMessage message = SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text(responseText)
                .build();
        try {
            execute(message);
        } catch (TelegramApiException e) {
            // Log exceptions via SLF4J / Logback in production
//            e.printStackTrace();
        }
    }

    @Override
    public String getBotUsername() {
        return this.botUserName;
    }
}
