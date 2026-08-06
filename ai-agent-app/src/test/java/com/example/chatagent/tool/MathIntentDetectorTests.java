package com.example.chatagent.tool;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MathIntentDetectorTests {

    private final MathIntentDetector detector = new MathIntentDetector();

    @Test
    void detectsChineseAdditionAndSubtraction() {
        assertThat(detector.isAdditionOrSubtraction("请计算 123.45 加上 67.89")).isTrue();
        assertThat(detector.isAdditionOrSubtraction("1000 减去 1000.25 等于多少？")).isTrue();
    }

    @Test
    void detectsSymbolExpression() {
        assertThat(detector.isAdditionOrSubtraction("计算 10 + 20")).isTrue();
        assertThat(detector.isAdditionOrSubtraction("计算 10 - 20")).isTrue();
    }

    @Test
    void doesNotTreatProgrammingQuestionAsCalculation() {
        assertThat(detector.isAdditionOrSubtraction("Java 如何实现加减法？")).isFalse();
    }
}
