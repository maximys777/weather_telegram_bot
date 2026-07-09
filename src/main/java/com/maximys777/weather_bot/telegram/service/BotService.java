package com.maximys777.weather_bot.telegram.service;

import com.maximys777.weather_bot.user.entity.BotState;
import com.maximys777.weather_bot.user.entity.CityEntity;
import com.maximys777.weather_bot.user.entity.UserEntity;
import com.maximys777.weather_bot.user.repository.CityRepository;
import com.maximys777.weather_bot.user.repository.UserRepository;
import com.maximys777.weather_bot.weather.dto.request.CityRequest;
import com.maximys777.weather_bot.weather.dto.response.WeatherData;
import com.maximys777.weather_bot.weather.service.WeatherService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BotService extends TelegramLongPollingBot {

    private final String botUserName;
    private final WeatherService weatherService;
    private final UserRepository userRepository;
    private final CityRepository cityRepository;

    public BotService(TelegramBotsApi botsApi,
                      @Value("${telegram.bot.username}") String botUserName,
                      @Value("${telegram.secret.token}") String botToken, WeatherService weatherService, UserRepository userRepository, CityRepository cityRepository) throws TelegramApiException {
        super(botToken);
        this.botUserName = botUserName;
        this.weatherService = weatherService;
        this.userRepository = userRepository;
        this.cityRepository = cityRepository;

        botsApi.registerBot(this);
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String incomingMessage = update.getMessage().getText();
            long chatId = update.getMessage().getChatId();
            CityRequest request = new CityRequest(incomingMessage);
            String userName = update.getMessage().getFrom().getUserName();

            UserEntity user = userRepository.findByChatId(chatId).orElseGet(() -> {
                UserEntity newUser = UserEntity.builder()
                        .chatId(chatId)
                        .userName(userName)
                        .countOfMessages(0L)
                        .botState(BotState.DEFAULT)
                        .isActive(true)
                        .build();

                return userRepository.save(newUser);
            });

            user.setCountOfMessages(user.getCountOfMessages() + 1);

            switch (user.getBotState()) {
                case WAITING_FOR_CITY -> handleCityInput(chatId, request.cityName(), user);
                case DEFAULT -> handleDefaultState(chatId, incomingMessage, user);
            }
        }
    }

    private SendMessage sendMenuKeyboard(Long chatId) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("Главное меню:");

        ReplyKeyboardMarkup keyboardMarkup = new ReplyKeyboardMarkup();
        keyboardMarkup.setResizeKeyboard(true);
        keyboardMarkup.setSelective(true);

        List<KeyboardRow> keyboardRows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(new KeyboardButton("🌤 Узнать погоду"));

        KeyboardRow row2 = new KeyboardRow();
        row2.add(new KeyboardButton("⚙️ Настройки"));
        row2.add(new KeyboardButton("📍 Сменить город"));

        keyboardRows.add(row1);
        keyboardRows.add(row2);

        keyboardMarkup.setKeyboard(keyboardRows);
        message.setReplyMarkup(keyboardMarkup);

        return message;
    }

    private void sendTextMessage(SendMessage sendMessage) {
        try {
            execute(sendMessage);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void handleDefaultState(Long chatId, String message, UserEntity user) {
        if (message.equals("📍 Сменить город")) {
            user.setBotState(BotState.WAITING_FOR_CITY);
            userRepository.save(user);

            SendMessage response = new SendMessage(String.valueOf(chatId), "Введите название вашего города и страны через запятую (например: Киев, Украина)");
            sendTextMessage(response);
        } else if (message.equals("🌤 Узнать погоду")) {
            if (user.getCities().isEmpty()) {
                sendTextMessage(new SendMessage(String.valueOf(chatId), "Сначала укажите ваш город, нажав 📍 Сменить город"));
            } else {
                String cityNames = user.getCities().stream()
                        .map(CityEntity::getCityName)
                        .collect(Collectors.joining(", "));

                sendTextMessage(new SendMessage(String.valueOf(chatId), "Запрашиваю погоду для: " + cityNames));

                for (CityEntity city : user.getCities()) {
                    try {
                        WeatherData weatherData = weatherService.getWeatherData(city.getCityName());

                        String weatherReport = String.format(
                                "🌍 Город: %s" +
                                        "🌡 Температура: %.1f°C" +
                                        "🌤 На улице: %s",
                                city.getCityName(),
                                weatherData.current().temp_c(),
                                weatherData.current().condition().text());

                        sendTextMessage(new SendMessage(String.valueOf(chatId), weatherReport));
                    } catch (Exception e) {
                        sendTextMessage(new SendMessage(String.valueOf(chatId), "❌ Не удалось получить погоду для города: " + city.getCityName()));
                    }
                }
            }
        } else {
            userRepository.save(user);
            SendMessage keyBoard = sendMenuKeyboard(user.getChatId());
            sendTextMessage(keyBoard);
        }
    }

    private void handleCityInput(Long chatId, String city, UserEntity user) {
        try {
            weatherService.getWeatherData(city.trim());

            CityEntity cityEntity = cityRepository.findByCityName(city).orElseGet(() -> {
                CityEntity newCity = CityEntity.builder()
                        .cityName(city)
                        .build();

                return cityRepository.save(newCity);
            });

            user.getCities().add(cityEntity);
            user.setBotState(BotState.DEFAULT);
            userRepository.save(user);

            SendMessage message = new SendMessage(String.valueOf(chatId), "✅ Город " + city + " успешно добавлен в ваш список!");
            message.setReplyMarkup(sendMenuKeyboard(chatId).getReplyMarkup());
            sendTextMessage(message);
        } catch (Exception e) {
            SendMessage errorMessage = new SendMessage(String.valueOf(chatId), "❌ Не удалось найти такой город. Попробуйте уточнить запрос (например: Киев, Украина)");
            sendTextMessage(errorMessage);
        }
    }

    @Override
    public String getBotUsername() {
        return this.botUserName;
    }
}
