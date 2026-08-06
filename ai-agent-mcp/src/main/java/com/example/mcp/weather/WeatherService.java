package com.example.mcp.weather;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Service
public class WeatherService {

    private final Clock clock;

    public WeatherService(Clock clock) {
        this.clock = clock;
    }

    public WeatherResult query(String dateText) {
        try {
            LocalDate date = LocalDate.parse(dateText);
            String weather = date.equals(LocalDate.now(clock)) ? "雨天" : "晴天";
            System.out.println("today date = " + dateText);
            return new WeatherResult(date, weather);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("日期格式必须为 yyyy-MM-dd: " + dateText, exception);
        }
    }

    public record WeatherResult(LocalDate date, String weather) {
        public String asText() {
            return "日期：%s，天气：%s".formatted(date, weather);
        }
    }
}
