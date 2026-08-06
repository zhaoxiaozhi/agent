package com.example.chatagent.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ParagraphDocumentSplitterTests {

    private final ParagraphDocumentSplitter splitter = new ParagraphDocumentSplitter(200, 100);

    @Test
    void splitsByParagraphAndKeepsShortParagraphsSeparate() {
        List<TextSegment> segments = splitter.split(Document.from("第一段。\n\n第二段。"));

        assertThat(segments).extracting(TextSegment::text)
                .containsExactly("第一段。", "第二段。");
    }

    @Test
    void limitsLongParagraphToTwoHundredCharactersWithOneHundredOverlap() {
        String paragraph = "甲".repeat(350);
        List<TextSegment> segments = splitter.split(Document.from(paragraph));

        assertThat(segments).hasSize(3);
        assertThat(segments).allMatch(segment -> segment.text().length() <= 200);
        assertThat(segments.get(0).text().substring(100))
                .isEqualTo(segments.get(1).text().substring(0, 100));
        assertThat(segments.get(1).text().substring(100))
                .isEqualTo(segments.get(2).text().substring(0, 100));
    }

    @Test
    void addsCurrentMarkdownHeadingPathToSegmentMetadata() {
        List<TextSegment> segments = splitter.split(Document.from("""
                # Java 学习路线

                ## 阶段 1

                ### 知识

                - Java 基础语法
                - 面向对象
                """));

        assertThat(segments.getLast().metadata().getString("section"))
                .isEqualTo("Java 学习路线 > 阶段 1 > 知识");
        assertThat(segments.getLast().text()).doesNotContain("章节:");
    }
}
