package com.example.chatagent.config;

import com.example.chatagent.agent.ChatAssistant;
import com.example.chatagent.agent.StreamingChatAssistant;
import com.example.chatagent.memory.InMemoryChatMemoryStore;
import com.example.chatagent.mcp.WeatherMcpTool;
import com.example.chatagent.tool.MathCalculationTool;
import com.example.chatagent.tool.OrderProcessingSkillTool;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaStreamingChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.skills.Skills;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class AgentConfiguration {

    @Bean
    OllamaChatModel chatModel(AgentProperties properties,
                              ChatModelListener chatModelListener) {
        return OllamaChatModel.builder()
                .baseUrl(properties.baseUrl())
                .modelName(properties.modelName())
                .temperature(properties.temperature())
                .timeout(properties.timeout())
                .listeners(List.of(chatModelListener))
                .build();
    }

    @Bean
    OllamaStreamingChatModel streamingChatModel(AgentProperties properties,
                                                ChatModelListener chatModelListener) {
        return OllamaStreamingChatModel.builder()
                .baseUrl(properties.baseUrl())
                .modelName(properties.modelName())
                .temperature(properties.temperature())
                .timeout(properties.timeout())
                .listeners(List.of(chatModelListener))
                .build();
    }

    @Bean
    ChatAssistant chatAssistant(OllamaChatModel chatModel,
                                InMemoryChatMemoryStore memoryStore,
                                AgentProperties properties,
                                ContentRetriever contentRetriever,
                                WeatherMcpTool weatherMcpTool,
                                MathCalculationTool mathCalculationTool,
                                OrderProcessingSkillTool orderProcessingSkillTool,
                                Skills orderProcessingSkills) {
        return AiServices.builder(ChatAssistant.class)
                .chatModel(chatModel)
                .contentRetriever(contentRetriever)
                .tools(weatherMcpTool, mathCalculationTool, orderProcessingSkillTool)
                .toolProvider(orderProcessingSkills.toolProvider())
                .maxSequentialToolsInvocations(10)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(properties.memoryMaxMessages())
                        .chatMemoryStore(memoryStore)
                        .build())
                .build();
    }

    @Bean
    StreamingChatAssistant streamingChatAssistant(OllamaStreamingChatModel streamingChatModel,
                                                  InMemoryChatMemoryStore memoryStore,
                                                  AgentProperties properties,
                                                  ContentRetriever contentRetriever,
                                                  WeatherMcpTool weatherMcpTool,
                                                  MathCalculationTool mathCalculationTool,
                                                  OrderProcessingSkillTool orderProcessingSkillTool,
                                                  Skills orderProcessingSkills) {
        return AiServices.builder(StreamingChatAssistant.class)
                .streamingChatModel(streamingChatModel)
                .contentRetriever(contentRetriever)
                .tools(weatherMcpTool, mathCalculationTool, orderProcessingSkillTool)
                .toolProvider(orderProcessingSkills.toolProvider())
                .maxSequentialToolsInvocations(10)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(properties.memoryMaxMessages())
                        .chatMemoryStore(memoryStore)
                        .build())
                .build();
    }
}
