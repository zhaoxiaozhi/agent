package com.example.chatagent.api;

import com.example.chatagent.mcp.WeatherMcpTool;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private final WeatherMcpTool weatherMcpTool;

    public WeatherController(WeatherMcpTool weatherMcpTool) {
        this.weatherMcpTool = weatherMcpTool;
    }

    @GetMapping
    public Map<String, String> query(@RequestParam String date) {
        return Map.of(
                "date", date,
                "result", weatherMcpTool.queryWeather(date)
        );
    }
}
