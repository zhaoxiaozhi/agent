package com.example.mcp.config;

import com.example.mcp.weather.WeatherService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.HttpServletStreamableServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;
import java.util.Map;

@Configuration
public class McpServerConfiguration {

    public static final String WEATHER_TOOL_NAME = "query_weather";

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    McpJsonMapper mcpJsonMapper(ObjectMapper objectMapper) {
        return new JacksonMcpJsonMapper(objectMapper.copy());
    }

    @Bean
    HttpServletStreamableServerTransportProvider streamableTransportProvider(McpJsonMapper jsonMapper) {
        return HttpServletStreamableServerTransportProvider.builder()
                .jsonMapper(jsonMapper)
                .mcpEndpoint("/mcp")
                .build();
    }

    @Bean
    ServletRegistrationBean<HttpServletStreamableServerTransportProvider> mcpServlet(
            HttpServletStreamableServerTransportProvider transportProvider) {
        ServletRegistrationBean<HttpServletStreamableServerTransportProvider> registration =
                new ServletRegistrationBean<>(transportProvider, "/mcp");
        registration.setName("mcpStreamableHttpServlet");
        registration.setLoadOnStartup(1);
        return registration;
    }

    @Bean(destroyMethod = "close")
    McpSyncServer weatherMcpServer(HttpServletStreamableServerTransportProvider transportProvider,
                                   McpJsonMapper jsonMapper,
                                   WeatherService weatherService) {
        McpSchema.JsonSchema inputSchema = new McpSchema.JsonSchema(
                "object",
                Map.of("date", Map.of(
                        "type", "string",
                        "format", "date",
                        "description", "要查询的日期，格式为 yyyy-MM-dd"
                )),
                List.of("date"),
                false,
                null,
                null
        );

        McpSchema.Tool weatherTool = McpSchema.Tool.builder()
                .name(WEATHER_TOOL_NAME)
                .title("查询天气")
                .description("查询指定日期的天气；当天返回雨天，其他日期返回晴天")
                .inputSchema(inputSchema)
                .build();

        SyncToolSpecification weatherToolSpecification = SyncToolSpecification.builder()
                .tool(weatherTool)
                .callHandler((exchange, request) -> callWeatherTool(request, weatherService))
                .build();

        return McpServer.sync(transportProvider)
                .jsonMapper(jsonMapper)
                .serverInfo("ai-agent-mcp-weather", "1.0.0")
                .instructions("提供按日期查询天气的 MCP 工具")
                .capabilities(McpSchema.ServerCapabilities.builder().tools(false).build())
                .tools(weatherToolSpecification)
                .build();
    }

    private McpSchema.CallToolResult callWeatherTool(McpSchema.CallToolRequest request,
                                                     WeatherService weatherService) {
        try {
            Object date = request.arguments().get("date");
            if (date == null || date.toString().isBlank()) {
                throw new IllegalArgumentException("date 参数不能为空");
            }

            WeatherService.WeatherResult result = weatherService.query(date.toString());
            return McpSchema.CallToolResult.builder()
                    .addTextContent(result.asText())
                    .structuredContent(Map.of(
                            "date", result.date().toString(),
                            "weather", result.weather()
                    ))
                    .isError(false)
                    .build();
        } catch (IllegalArgumentException exception) {
            return McpSchema.CallToolResult.builder()
                    .addTextContent(exception.getMessage())
                    .isError(true)
                    .build();
        }
    }
}
