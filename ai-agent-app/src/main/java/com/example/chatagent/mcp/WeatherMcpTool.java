package com.example.chatagent.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class WeatherMcpTool {

    private static final String WEATHER_TOOL_NAME = "query_weather";

    private final McpWeatherProperties properties;
    private final McpJsonMapper jsonMapper;
    private volatile McpSyncClient client;

    public WeatherMcpTool(McpWeatherProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.jsonMapper = new JacksonMcpJsonMapper(objectMapper.copy());
    }

    @Tool("通过 MCP 服务查询指定日期的天气。用户询问天气时必须调用此工具，不要自行猜测天气")
    public String queryWeather(@P("日期，格式必须为 yyyy-MM-dd") String date) {
        McpSchema.CallToolResult result = client().callTool(
                McpSchema.CallToolRequest.builder()
                        .name(WEATHER_TOOL_NAME)
                        .arguments(Map.of("date", date))
                        .build()
        );

        String message = result.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(McpSchema.TextContent.class::cast)
                .map(McpSchema.TextContent::text)
                .findFirst()
                .orElse("MCP 天气服务没有返回文本结果");

        if (Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException("MCP 天气查询失败: " + message);
        }
        return message;
    }

    private McpSyncClient client() {
        McpSyncClient current = client;
        if (current != null) {
            return current;
        }

        synchronized (this) {
            if (client == null) {
                HttpClientStreamableHttpTransport transport = HttpClientStreamableHttpTransport
                        .builder(properties.baseUrl())
                        .endpoint(properties.endpoint())
                        .connectTimeout(properties.connectTimeout())
                        .jsonMapper(jsonMapper)
                        .build();

                McpSyncClient createdClient = McpClient.sync(transport)
                        .requestTimeout(properties.requestTimeout())
                        .initializationTimeout(properties.requestTimeout())
                        .build();
                createdClient.initialize();
                verifyWeatherTool(createdClient);
                client = createdClient;
            }
            return client;
        }
    }

    private void verifyWeatherTool(McpSyncClient mcpClient) {
        boolean weatherToolExists = mcpClient.listTools().tools().stream()
                .anyMatch(tool -> WEATHER_TOOL_NAME.equals(tool.name()));
        if (!weatherToolExists) {
            mcpClient.closeGracefully();
            throw new IllegalStateException("MCP 服务未提供工具: " + WEATHER_TOOL_NAME);
        }
    }

    @PreDestroy
    void close() {
        McpSyncClient current = client;
        if (current != null) {
            current.closeGracefully();
        }
    }
}
