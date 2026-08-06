package com.example.mcp.weather;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WeatherServiceTests {

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-08-05T10:00:00Z"),
            ZoneId.of("Asia/Shanghai")
    );
    private final WeatherService weatherService = new WeatherService(clock);

    @Test
    void returnsRainForCurrentDate() {
        assertThat(weatherService.query("2026-08-05").weather()).isEqualTo("雨天");
    }

    @Test
    void returnsSunnyForOtherDate() {
        assertThat(weatherService.query("2026-08-06").weather()).isEqualTo("晴天");
    }

    @Test
    void rejectsInvalidDate() {
        assertThatThrownBy(() -> weatherService.query("2026/08/05"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("yyyy-MM-dd");
    }
}
