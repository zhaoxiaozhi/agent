package com.example.chatagent.mcp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherIntentRouterTests {

    private final WeatherIntentRouter router = new WeatherIntentRouter();

    @Test
    void routesWeatherQuestionWithIsoDate() {
        assertThat(router.weatherDate("请查询2026-08-05的天气"))
                .contains("2026-08-05");
    }

    @Test
    void doesNotRouteDocumentQuestion() {
        assertThat(router.weatherDate("文档中 Java 8 有哪些新特性？"))
                .isEmpty();
    }

    @Test
    void leavesWeatherQuestionWithoutDateToAssistant() {
        assertThat(router.weatherDate("今天天气怎么样？"))
                .isEmpty();
    }
}
