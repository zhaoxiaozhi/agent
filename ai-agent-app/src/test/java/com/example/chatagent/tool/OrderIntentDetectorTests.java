package com.example.chatagent.tool;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderIntentDetectorTests {

    private final OrderIntentDetector detector = new OrderIntentDetector();

    @Test
    void detectsOrderProcessingRequest() {
        assertThat(detector.isOrderProcessingRequest("请处理订单 ORDER-1"))
                .isTrue();
    }

    @Test
    void doesNotTreatOrderKnowledgeQuestionAsExecution() {
        assertThat(detector.isOrderProcessingRequest("文档中订单是什么意思？"))
                .isFalse();
    }
}
