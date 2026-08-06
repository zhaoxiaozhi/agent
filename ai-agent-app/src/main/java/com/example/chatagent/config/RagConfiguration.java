package com.example.chatagent.config;

import com.example.chatagent.rag.CustomDocumentLoader;
import com.example.chatagent.rag.ParagraphDocumentSplitter;
import com.example.chatagent.tool.MathIntentDetector;
import com.example.chatagent.tool.OrderIntentDetector;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class RagConfiguration {

    private static final Logger log = LoggerFactory.getLogger(RagConfiguration.class);

    @Bean
    OllamaEmbeddingModel embeddingModel(AgentProperties properties) {
        return OllamaEmbeddingModel.builder()
                .baseUrl(properties.baseUrl())
                .modelName(properties.embeddingModelName())
                .timeout(properties.timeout())
                .build();
    }

    @Bean
    InMemoryEmbeddingStore<TextSegment> embeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    @Bean
    DocumentSplitter documentSplitter(AgentProperties properties) {
        return new ParagraphDocumentSplitter(
                properties.maxSegmentSize(),
                properties.maxOverlapSize()
        );
    }

    @Bean
    ContentRetriever contentRetriever(AgentProperties properties,
                                      CustomDocumentLoader documentLoader,
                                      DocumentSplitter documentSplitter,
                                      OllamaEmbeddingModel embeddingModel,
                                      InMemoryEmbeddingStore<TextSegment> embeddingStore,
                                      MathIntentDetector mathIntentDetector,
                                      OrderIntentDetector orderIntentDetector) {
        if (!properties.ragEnabled()) {
            return query -> List.of();
        }

        List<Document> documents = documentLoader.load(properties.documentsLocation());
        if (documents.isEmpty()) {
            throw new IllegalStateException("没有找到可加载的 RAG 文档: " + properties.documentsLocation());
        }

        List<TextSegment> segments = documentSplitter.splitAll(documents);
        ingestInBatches(segments, properties.embeddingBatchSize(), embeddingModel, embeddingStore);

        log.info("RAG 文档加载完成: documents={}, segments={}, store=in-memory",
                documents.size(), segments.size());

        ContentRetriever documentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(properties.retrievalMaxResults())
                .minScore(properties.retrievalMinScore())
                .build();

        return query -> mathIntentDetector.isAdditionOrSubtraction(query.text())
                        || orderIntentDetector.isOrderProcessingRequest(query.text())
                ? List.of()
                : documentRetriever.retrieve(query);
    }

    private void ingestInBatches(List<TextSegment> segments,
                                 int batchSize,
                                 OllamaEmbeddingModel embeddingModel,
                                 InMemoryEmbeddingStore<TextSegment> embeddingStore) {
        for (int start = 0; start < segments.size(); start += batchSize) {
            int end = Math.min(start + batchSize, segments.size());
            List<TextSegment> batch = segments.subList(start, end);
            List<TextSegment> embeddingInput = batch.stream()
                    .map(this::withSectionContext)
                    .toList();
            List<Embedding> embeddings = embeddingModel.embedAll(embeddingInput).content();
            embeddingStore.addAll(embeddings, batch);
        }
    }

    private TextSegment withSectionContext(TextSegment segment) {
        String section = segment.metadata().getString("section");
        if (section == null || section.isBlank()) {
            return segment;
        }
        return TextSegment.from("章节: " + section + "\n" + segment.text(), segment.metadata());
    }
}
