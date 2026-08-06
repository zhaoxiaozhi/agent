package com.example.chatagent.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.segment.TextSegment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ParagraphDocumentSplitter implements DocumentSplitter {

    private static final Pattern MARKDOWN_HEADING = Pattern.compile("^(#{1,6})\\s+(.+)$");

    private final int maxSegmentSize;
    private final int maxOverlapSize;

    public ParagraphDocumentSplitter(int maxSegmentSize, int maxOverlapSize) {
        if (maxSegmentSize <= 0) {
            throw new IllegalArgumentException("maxSegmentSize 必须大于 0");
        }
        if (maxOverlapSize < 0 || maxOverlapSize >= maxSegmentSize) {
            throw new IllegalArgumentException("maxOverlapSize 必须大于等于 0 且小于 maxSegmentSize");
        }
        this.maxSegmentSize = maxSegmentSize;
        this.maxOverlapSize = maxOverlapSize;
    }

    @Override
    public List<TextSegment> split(Document document) {
        List<TextSegment> segments = new ArrayList<>();
        String[] paragraphs = document.text().split("\\R\\s*\\R+");
        String[] headings = new String[6];
        int segmentIndex = 0;

        for (String rawParagraph : paragraphs) {
            String paragraph = rawParagraph.strip();
            if (paragraph.isEmpty()) {
                continue;
            }

            updateHeadings(paragraph, headings);
            String section = currentSection(headings);

            int start = 0;
            while (start < paragraph.length()) {
                int end = Math.min(start + maxSegmentSize, paragraph.length());
                Metadata metadata = document.metadata().copy().put("segment_index", segmentIndex++);
                if (!section.isEmpty()) {
                    metadata.put("section", section);
                }
                segments.add(TextSegment.from(paragraph.substring(start, end), metadata));

                if (end == paragraph.length()) {
                    break;
                }
                start = end - maxOverlapSize;
            }
        }

        return segments;
    }

    private void updateHeadings(String paragraph, String[] headings) {
        Matcher matcher = MARKDOWN_HEADING.matcher(paragraph);
        if (!matcher.matches()) {
            return;
        }

        int level = matcher.group(1).length();
        headings[level - 1] = matcher.group(2).strip();
        Arrays.fill(headings, level, headings.length, null);
    }

    private String currentSection(String[] headings) {
        return Arrays.stream(headings)
                .filter(heading -> heading != null && !heading.isBlank())
                .reduce((parent, child) -> parent + " > " + child)
                .orElse("");
    }
}
