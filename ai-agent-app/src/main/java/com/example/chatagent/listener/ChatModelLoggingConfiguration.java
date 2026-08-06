package com.example.chatagent.listener;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.listener.ChatModelErrorContext;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Configuration
public class ChatModelLoggingConfiguration {

    private static final Logger log = LoggerFactory.getLogger(ChatModelLoggingConfiguration.class);
    private static final String REQUEST_ID_ATTRIBUTE = "llm-request-id";

    @Bean
    ChatModelListener chatModelListener() {
        return new ChatModelListener() {
            @Override
            public void onRequest(ChatModelRequestContext context) {
                String requestId = UUID.randomUUID().toString();
                context.attributes().put(REQUEST_ID_ATTRIBUTE, requestId);

                ChatRequest request = context.chatRequest();
                ChatRequestParameters parameters = request.parameters();

                log.info("""
                                [LLM 请求] requestId={}, provider={}
                                model={}, temperature={}, topP={}, topK={}, maxOutputTokens={}
                                frequencyPenalty={}, presencePenalty={}, stopSequences={}
                                toolChoice={}, toolSpecifications={}, responseFormat={}
                                messages={}
                                """,
                        requestId,
                        context.modelProvider(),
                        parameters.modelName(),
                        parameters.temperature(),
                        parameters.topP(),
                        parameters.topK(),
                        parameters.maxOutputTokens(),
                        parameters.frequencyPenalty(),
                        parameters.presencePenalty(),
                        parameters.stopSequences(),
                        parameters.toolChoice(),
                        parameters.toolSpecifications(),
                        parameters.responseFormat(),
                        request.messages());
            }

            @Override
            public void onResponse(ChatModelResponseContext context) {
                String requestId = requestId(context.attributes().get(REQUEST_ID_ATTRIBUTE));
                ChatResponse response = context.chatResponse();
                AiMessage aiMessage = response.aiMessage();
                TokenUsage tokenUsage = response.tokenUsage();

                log.info("""
                                [LLM 响应] requestId={}, provider={}
                                model={}, finishReason={}, tokenUsage={}
                                thinking={}
                                output={}
                                """,
                        requestId,
                        context.modelProvider(),
                        response.modelName(),
                        response.finishReason(),
                        formatTokenUsage(tokenUsage),
                        aiMessage.thinking(),
                        aiMessage.text());
            }

            @Override
            public void onError(ChatModelErrorContext context) {
                String requestId = requestId(context.attributes().get(REQUEST_ID_ATTRIBUTE));
                log.error("[LLM 异常] requestId={}, provider={}, messages={}",
                        requestId,
                        context.modelProvider(),
                        context.chatRequest().messages(),
                        context.error());
            }
        };
    }

    private String requestId(Object value) {
        return value == null ? "unknown" : value.toString();
    }

    private String formatTokenUsage(TokenUsage tokenUsage) {
        if (tokenUsage == null) {
            return "unavailable";
        }
        return "input=%s, output=%s, total=%s".formatted(
                tokenUsage.inputTokenCount(),
                tokenUsage.outputTokenCount(),
                tokenUsage.totalTokenCount());
    }
}
