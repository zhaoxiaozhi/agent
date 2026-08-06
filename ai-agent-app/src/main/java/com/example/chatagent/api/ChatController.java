package com.example.chatagent.api;

import com.example.chatagent.agent.ChatAssistant;
import com.example.chatagent.agent.StreamingChatAssistant;
import com.example.chatagent.mcp.WeatherIntentRouter;
import com.example.chatagent.mcp.WeatherMcpTool;
import com.example.chatagent.memory.InMemoryChatMemoryStore;
import dev.langchain4j.service.TokenStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatAssistant chatAssistant;
    private final StreamingChatAssistant streamingChatAssistant;
    private final InMemoryChatMemoryStore memoryStore;
    private final WeatherIntentRouter weatherIntentRouter;
    private final WeatherMcpTool weatherMcpTool;

    public ChatController(ChatAssistant chatAssistant,
                          StreamingChatAssistant streamingChatAssistant,
                          InMemoryChatMemoryStore memoryStore,
                          WeatherIntentRouter weatherIntentRouter,
                          WeatherMcpTool weatherMcpTool) {
        this.chatAssistant = chatAssistant;
        this.streamingChatAssistant = streamingChatAssistant;
        this.memoryStore = memoryStore;
        this.weatherIntentRouter = weatherIntentRouter;
        this.weatherMcpTool = weatherMcpTool;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request) {
        validate(request);
        String weatherAnswer = weatherAnswer(request);
        if (weatherAnswer != null) {
            return new ChatResponse(request.sessionId(), weatherAnswer);
        }
        String answer = chatAssistant.chat(request.sessionId(), request.message());
        return new ChatResponse(request.sessionId(), answer);
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestBody ChatRequest request) {
        validate(request);
        SseEmitter emitter = new SseEmitter(0L);
        String weatherAnswer = weatherAnswer(request);
        if (weatherAnswer != null) {
            send(emitter, "token", weatherAnswer);
            send(emitter, "done", "[DONE]");
            emitter.complete();
            return emitter;
        }
        TokenStream tokenStream = streamingChatAssistant.chat(request.sessionId(), request.message());

        tokenStream
                .onPartialResponse(token -> send(emitter, "token", token))
                .onCompleteResponse(ignored -> {
                    send(emitter, "done", "[DONE]");
                    emitter.complete();
                })
                .onError(emitter::completeWithError)
                .start();

        return emitter;
    }

    private String weatherAnswer(ChatRequest request) {
        return weatherIntentRouter.weatherDate(request.message())
                .map(date -> {
                    log.info("[智能体路由] sessionId={}, intent=weather, date={}, target=MCP",
                            request.sessionId(), date);
                    return weatherMcpTool.queryWeather(date);
                })
                .orElse(null);
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Map<String, String>> clear(@PathVariable String sessionId) {
        memoryStore.deleteMessages(sessionId);
        return ResponseEntity.ok(Map.of("message", "会话记忆已清除", "sessionId", sessionId));
    }

    private void send(SseEmitter emitter, String eventName, String data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
        } catch (IOException exception) {
            emitter.completeWithError(exception);
        }
    }

    private void validate(ChatRequest request) {
        if (request.sessionId() == null || request.sessionId().isBlank()) {
            throw new IllegalArgumentException("sessionId 不能为空");
        }
        if (request.sessionId().length() > 100) {
            throw new IllegalArgumentException("sessionId 最多 100 个字符");
        }
        if (request.message() == null || request.message().isBlank()) {
            throw new IllegalArgumentException("message 不能为空");
        }
        if (request.message().length() > 10_000) {
            throw new IllegalArgumentException("message 最多 10000 个字符");
        }
    }
}
