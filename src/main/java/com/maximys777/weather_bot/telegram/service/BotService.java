package com.maximys777.weather_bot.telegram.service;

import com.maximys777.weather_bot.user.entity.BotState;
import com.maximys777.weather_bot.user.entity.CityEntity;
import com.maximys777.weather_bot.user.entity.UserEntity;
import com.maximys777.weather_bot.user.repository.CityRepository;
import com.maximys777.weather_bot.user.repository.UserRepository;
import com.maximys777.weather_bot.weather.dto.request.CityRequest;
import com.maximys777.weather_bot.weather.dto.response.CurrentWeather;
import com.maximys777.weather_bot.weather.dto.response.DayForecast;
import com.maximys777.weather_bot.weather.dto.response.Location;
import com.maximys777.weather_bot.weather.dto.response.WeatherData;
import com.maximys777.weather_bot.weather.service.WeatherService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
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
        if (update.hasCallbackQuery()) {
            handleCallBack(update.getCallbackQuery());
        } else if (update.hasMessage() && update.getMessage().hasText()) {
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
                case WAITING_FOR_TIME -> handleTimeInput(chatId, incomingMessage, user);
                case DEFAULT -> handleDefaultState(chatId, incomingMessage, user);
            }
        }
    }

    private SendMessage sendMenuKeyboard(Long chatId) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("Главное меню");

        ReplyKeyboardMarkup keyboardMarkup = new ReplyKeyboardMarkup();
        keyboardMarkup.setResizeKeyboard(true);
        keyboardMarkup.setSelective(true);

        List<KeyboardRow> keyboardRows = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(new KeyboardButton("🌤 Узнать погоду"));

        KeyboardRow row2 = new KeyboardRow();
        row2.add(new KeyboardButton("⚙️ Настройки"));
        row2.add(new KeyboardButton("📍 Добавить город"));

        keyboardRows.add(row1);
        keyboardRows.add(row2);

        keyboardMarkup.setKeyboard(keyboardRows);
        message.setReplyMarkup(keyboardMarkup);

        return message;
    }

    public void sendTextMessage(SendMessage sendMessage) {
        try {
            execute(sendMessage);
        } catch (TelegramApiException e) {
            System.out.println("Что-то пошло не так" + e.getMessage());
        }
    }

    private void handleDefaultState(Long chatId, String message, UserEntity user) {
        switch (message) {
            case "📍 Добавить город" -> {
                user.setBotState(BotState.WAITING_FOR_CITY);
                userRepository.save(user);

                SendMessage response = new SendMessage(String.valueOf(chatId), "Введите название вашего города и страны через запятую (например: Киев, Украина)");
                sendTextMessage(response);
            }
            case "🌤 Узнать погоду" -> {
                if (user.getCities().isEmpty()) {
                    sendTextMessage(new SendMessage(String.valueOf(chatId), "Сначала укажите ваш город, нажав 📍 Добавить город"));
                } else {
                    String cityNames = user.getCities().stream()
                            .map(CityEntity::getCityName)
                            .collect(Collectors.joining(", "));

                    sendTextMessage(new SendMessage(String.valueOf(chatId), "Запрашиваю погоду для: " + cityNames));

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

                            sendTextMessage(new SendMessage(String.valueOf(chatId), weatherReport));
                        } catch (Exception e) {
                            sendTextMessage(new SendMessage(String.valueOf(chatId), "❌ Не удалось получить погоду для города: " + city.getCityName()));
                            System.out.println(e.getMessage());
                        }
                    }
                }
            }
            case "⚙️ Настройки" -> {
                SendMessage sendMessage = new SendMessage();
                sendMessage.setChatId(String.valueOf(chatId));
                sendMessage.setText("Ваш профиль и настройки:");

                InlineKeyboardMarkup markupInline = new InlineKeyboardMarkup();

                List<List<InlineKeyboardButton>> rowsInline = new ArrayList<>();

                List<InlineKeyboardButton> row1 = new ArrayList<>();
                List<InlineKeyboardButton> row2 = new ArrayList<>();

                InlineKeyboardButton citiesButton = new InlineKeyboardButton();
                citiesButton.setText("Посмотреть мои города");
                citiesButton.setCallbackData("show_cities");
                row1.add(citiesButton);

                InlineKeyboardButton notificationTime = new InlineKeyboardButton();
                notificationTime.setText("Настроить ежедневную рассылку");
                notificationTime.setCallbackData("notification_time");
                row2.add(notificationTime);

                rowsInline.add(row1);
                rowsInline.add(row2);

                markupInline.setKeyboard(rowsInline);
                sendMessage.setReplyMarkup(markupInline);

                sendTextMessage(sendMessage);
            }
            default -> {
                userRepository.save(user);
                SendMessage keyBoard = sendMenuKeyboard(user.getChatId());
                sendTextMessage(keyBoard);
            }
        }
    }

    private void handleCallBack(CallbackQuery callbackQuery) {
        String data = callbackQuery.getData();
        Long chatId = callbackQuery.getMessage().getChatId();

        if (data.equals("show_cities")) {
            UserEntity user = userRepository.findByChatId(chatId).orElseThrow();

            if (user.getCities().isEmpty()) {
                sendTextMessage(new SendMessage(String.valueOf(chatId), "У вас пока нет сохраненных городов."));
                return;
            }
            SendMessage sendMessage = new SendMessage();
            sendMessage.setChatId(String.valueOf(chatId));
            sendMessage.setText("Ваши города:");

            InlineKeyboardMarkup markupInline = new InlineKeyboardMarkup();

            List<List<InlineKeyboardButton>> rowsInline = new ArrayList<>();


            for (CityEntity city : user.getCities()) {
                InlineKeyboardButton deleteButton = new InlineKeyboardButton();

                deleteButton.setText("❌ Удалить " + city.getCityName());
                deleteButton.setCallbackData("delete_city:" + city.getId());

                List<InlineKeyboardButton> row = new ArrayList<>();
                row.add(deleteButton);

                rowsInline.add(row);
            }
            markupInline.setKeyboard(rowsInline);
            sendMessage.setReplyMarkup(markupInline);

            sendTextMessage(sendMessage);
        }

        if (data.startsWith("delete_city:")) {
            String cityIdStr = data.replace("delete_city:", "");
            Long cityId = Long.parseLong(cityIdStr);

            UserEntity user = userRepository.findByChatId(chatId).orElseThrow();

            user.getCities().stream()
                    .filter(city -> cityId.equals(city.getId()))
                    .findFirst().ifPresentOrElse(city ->
                            {
                                user.getCities().remove(city);
                                sendTextMessage(new SendMessage(String.valueOf(chatId), "Город успешно удалён."));
                            },
                            () -> sendTextMessage(new SendMessage(String.valueOf(chatId), "Этого города нет в вашем списке.")));
            userRepository.save(user);
        } else if (data.startsWith("notification_time")) {
            UserEntity user = userRepository.findByChatId(chatId).orElseThrow();

            user.setBotState(BotState.WAITING_FOR_TIME);

            userRepository.save(user);

            sendTextMessage(new SendMessage(String.valueOf(chatId),
                    "Введите время для ежедневной рассылки в формате ЧЧ:ММ (например, 07:30 или 18:00):"));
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

    private void handleTimeInput(Long chatId, String city, UserEntity user) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
            LocalTime parsedTime = LocalTime.parse(city.trim(), formatter);

            user.setBotState(BotState.DEFAULT);
            user.setNotificationTime(parsedTime);
            userRepository.save(user);

            SendMessage message = new SendMessage(String.valueOf(chatId), "Время рассылки успешно установлено на " + parsedTime);
            message.setReplyMarkup(sendMenuKeyboard(chatId).getReplyMarkup());
            sendTextMessage(message);
        } catch (DateTimeParseException e) {
            sendTextMessage(new SendMessage(String.valueOf(chatId), "Неверный формат времени. Пожалуйста, используйте формат ЧЧ:ММ (например, 07:30):"));
        }
    }

    @Override
    public String getBotUsername() {
        return this.botUserName;
    }
}
