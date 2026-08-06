package com.example.chatagent.tool;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.example.chatagent.tool.MathCalculationTool.Operation.ADD;
import static com.example.chatagent.tool.MathCalculationTool.Operation.SUBTRACT;
import static org.assertj.core.api.Assertions.assertThat;

class MathCalculationToolTests {

    private final MathCalculationTool tool = new MathCalculationTool();

    @Test
    void addsNumbersPrecisely() {
        assertThat(tool.calculate(new BigDecimal("0.1"), ADD, new BigDecimal("0.2")))
                .isEqualTo("0.3");
    }

    @Test
    void subtractsNumbersPrecisely() {
        assertThat(tool.calculate(new BigDecimal("1000"), SUBTRACT, new BigDecimal("1000.25")))
                .isEqualTo("-0.25");
    }

    @Test
    void formatsZeroWithoutScientificNotation() {
        assertThat(tool.calculate(new BigDecimal("1.00"), SUBTRACT, new BigDecimal("1")))
                .isEqualTo("0");
    }
}
