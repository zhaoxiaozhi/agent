package com.example.chatagent.tool;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderToolsTests {

    private final OrderTools tools = new OrderTools();

    @Test
    void acceptsPositivePaymentAmount() {
        assertThat(tools.chargePayment("ORDER-1", new BigDecimal("99.90")))
                .isEqualTo("扣款成功：99.90");
    }

    @Test
    void rejectsNonPositivePaymentAmount() {
        assertThatThrownBy(() -> tools.chargePayment("ORDER-1", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("订单金额必须大于0");
    }
}
