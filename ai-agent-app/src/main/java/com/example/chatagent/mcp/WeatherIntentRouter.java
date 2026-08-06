package com.example.chatagent.mcp;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class WeatherIntentRouter {

    private static final Pattern ISO_DATE = Pattern.compile("(?<!\\d)(\\d{4}-\\d{2}-\\d{2})(?!\\d)");

    public Optional<String> weatherDate(String message) {
        if (message == null || !message.contains("天气")) {
            return Optional.empty();
        }

        Matcher matcher = ISO_DATE.matcher(message);
        return matcher.find() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
