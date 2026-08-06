package com.example.chatagent.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Component
public class CustomDocumentLoader {

    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    public List<Document> load(String locationPattern) {
        try {
            Resource[] resources = resolver.getResources(locationPattern);
            List<Document> documents = new ArrayList<>();

            Arrays.stream(resources)
                    .filter(Resource::isReadable)
                    .filter(this::isSupportedDocument)
                    .forEach(resource -> documents.add(read(resource)));

            return documents;
        } catch (IOException exception) {
            throw new IllegalStateException("加载 RAG 文档失败: " + locationPattern, exception);
        }
    }

    private boolean isSupportedDocument(Resource resource) {
        String filename = resource.getFilename();
        if (filename == null) {
            return false;
        }
        String lowercaseName = filename.toLowerCase(Locale.ROOT);
        return lowercaseName.endsWith(".md") || lowercaseName.endsWith(".txt");
    }

    private Document read(Resource resource) {
        try (InputStream inputStream = resource.getInputStream()) {
            String text = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            Metadata metadata = new Metadata()
                    .put(Document.FILE_NAME, resource.getFilename())
                    .put("source", resource.getDescription());
            return Document.from(text, metadata);
        } catch (IOException exception) {
            throw new IllegalStateException("读取文档失败: " + resource.getDescription(), exception);
        }
    }
}
