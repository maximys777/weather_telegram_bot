# 🌤 Weather Telegram Bot
<img width="810" height="440" alt="image" src="https://github.com/user-attachments/assets/9a7171ba-69c2-4b5d-bc86-cfcefd7b9658" />
<img width="792" height="326" alt="image" src="https://github.com/user-attachments/assets/aee09072-59e8-465c-bb69-91d79e8d440f" />
<img width="808" height="650" alt="image" src="https://github.com/user-attachments/assets/ee99c996-51d4-4b6b-aa26-cc9fdf4cf53b" />



![Java](https://img.shields.io/badge/Java-21-orange?logo=java)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.x-brightgreen?logo=spring-boot)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Ready-blue?logo=docker)

A Spring Boot-based Telegram bot that fetches current weather and daily forecasts from WeatherAPI, allows users to manage multiple cities, and sends scheduled daily weather notifications.

## Features
- **Interactive UI** – Reply keyboards for main navigation and inline keyboards for settings.
- **City Management** – Users can add multiple cities. The bot validates inputs via WeatherAPI and stores relations in the database.
- **Detailed Forecasts** – Displays location, local time, current condition, actual/feels-like temperature, and daily min/max limits.
- **Daily Notifications** – Users can set a specific time (HH:MM). A background scheduler triggers personalized weather reports daily.
- **Health Check** – `/health` endpoint configured for liveness probes and preventing cloud-hosting hibernation.

## Technical Stack

| Category | Technology |
| :--- | :--- |
| **Framework** | Spring Boot |
| **Language** | Java 21 |
| **Telegram API** | `telegrambots-spring-boot-starter` |
| **External API** | WeatherAPI.com (via Spring WebClient) |
| **Database** | PostgreSQL |
| **Migrations** | Liquibase |
| **Scheduling** | Spring `@Scheduled` |
| **Containerization**| Docker |

## Configuration
The application relies on environment variables for security. You must provide the following variables before running:

| Variable | Description |
| :--- | :--- |
| `DB_URL` | JDBC URL for PostgreSQL (e.g. `jdbc:postgresql://localhost:5432/weather`) |
| `DB_USERNAME` | PostgreSQL username |
| `DB_PASSWORD` | PostgreSQL password |
| `TG_SECRET` | Telegram bot token (from @BotFather) |
| `TG_BOT_USERNAME` | Bot username (without `@`) |
| `WEATHER_TOKEN` | API key from [WeatherAPI.com](https://www.weatherapi.com/) |
