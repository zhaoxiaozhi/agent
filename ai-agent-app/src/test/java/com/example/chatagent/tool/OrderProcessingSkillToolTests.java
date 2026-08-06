package com.example.chatagent.tool;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderProcessingSkillToolTests {

    @Test
    void executesSuccessStepsInStrictOrder() {
        OrderTools tools = successfulOrderTools();
        OrderProcessingSkillTool skillTool = new OrderProcessingSkillTool(tools);

        String result = skillTool.processOrder(
                "ORDER-1", new BigDecimal("99.90"), "buyer@example.com");

        assertThat(result).startsWith("订单处理成功");
        InOrder order = inOrder(tools);
        order.verify(tools).validateOrder("ORDER-1");
        order.verify(tools).reserveInventory("ORDER-1");
        order.verify(tools).chargePayment("ORDER-1", new BigDecimal("99.90"));
        order.verify(tools).sendConfirmationEmail("ORDER-1", "buyer@example.com");
        verify(tools, never()).rollbackOrder("ORDER-1");
    }

    @Test
    void rollsBackAndStopsWhenAmountIsNotPositive() {
        OrderTools tools = successfulOrderTools();
        when(tools.rollbackOrder("ORDER-1")).thenReturn("订单已回滚");
        OrderProcessingSkillTool skillTool = new OrderProcessingSkillTool(tools);

        String result = skillTool.processOrder("ORDER-1", BigDecimal.ZERO, "buyer@example.com");

        assertThat(result)
                .contains("订单处理失败：订单金额必须大于0")
                .contains("回滚结果：订单已回滚");
        InOrder order = inOrder(tools);
        order.verify(tools).validateOrder("ORDER-1");
        order.verify(tools).reserveInventory("ORDER-1");
        order.verify(tools).rollbackOrder("ORDER-1");
        verify(tools, never()).chargePayment("ORDER-1", BigDecimal.ZERO);
        verify(tools, never()).sendConfirmationEmail("ORDER-1", "buyer@example.com");
    }

    private OrderTools successfulOrderTools() {
        OrderTools tools = mock(OrderTools.class);
        when(tools.validateOrder("ORDER-1")).thenReturn("订单ORDER-1有效，状态：NEW");
        when(tools.reserveInventory("ORDER-1")).thenReturn("库存预留成功");
        when(tools.chargePayment("ORDER-1", new BigDecimal("99.90"))).thenReturn("扣款成功：99.90");
        when(tools.sendConfirmationEmail("ORDER-1", "buyer@example.com"))
                .thenReturn("邮件已发送至：buyer@example.com");
        return tools;
    }
}
