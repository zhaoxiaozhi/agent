package com.example.chatagent.tool;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MathIntentDetector {

    private static final Pattern NUMBER = Pattern.compile("(?<![\\w.])[-+]?\\d+(?:\\.\\d+)?(?![\\w.])");

    public boolean isAdditionOrSubtraction(String message) {
        if (message == null || !containsSupportedOperator(message)) {
            return false;
        }

        Matcher matcher = NUMBER.matcher(message);
        int numberCount = 0;
        while (matcher.find() && numberCount < 2) {
            numberCount++;
        }
        return numberCount >= 2;
    }

    private boolean containsSupportedOperator(String message) {
        return message.contains("加")
                || message.contains("减")
                || message.contains("+")
                || message.contains(" - ")
                || message.toLowerCase().contains("plus")
                || message.toLowerCase().contains("minus");
    }
}
