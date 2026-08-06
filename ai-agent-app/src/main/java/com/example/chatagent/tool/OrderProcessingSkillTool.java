package com.example.chatagent.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class OrderProcessingSkillTool {

    private static final Logger log = LoggerFactory.getLogger(OrderProcessingSkillTool.class);

    private final OrderTools orderTools;

    public OrderProcessingSkillTool(OrderTools orderTools) {
        this.orderTools = orderTools;
    }

    @Tool("按照订单技能的固定事务流程处理订单。必须先激活 order-processing 技能，然后调用本工具一次")
    public String processOrder(
            @P("订单编号") String orderId,
            @P("订单金额，必须大于0") BigDecimal amount,
            @P("接收确认邮件的邮箱") String email) {
        List<String> completedSteps = new ArrayList<>();
        try {
            String validation = orderTools.validateOrder(orderId);
            requireContains(validation, "状态：NEW", "只允许处理状态为NEW的订单");
            completedSteps.add(validation);
            logStep(orderId, 1, "validateOrder", validation);

            String reservation = orderTools.reserveInventory(orderId);
            requireContains(reservation, "成功", "库存预留失败");
            completedSteps.add(reservation);
            logStep(orderId, 2, "reserveInventory", reservation);

            if (amount == null || amount.signum() <= 0) {
                throw new IllegalStateException("订单金额必须大于0");
            }
            String payment = orderTools.chargePayment(orderId, amount);
            requireContains(payment, "成功", "扣款失败");
            completedSteps.add(payment);
            logStep(orderId, 3, "chargePayment", payment);

            String confirmation = orderTools.sendConfirmationEmail(orderId, email);
            requireContains(confirmation, "已发送", "确认邮件发送失败");
            completedSteps.add(confirmation);
            logStep(orderId, 4, "sendConfirmationEmail", confirmation);

            return "订单处理成功：" + String.join("；", completedSteps);
        } catch (Exception exception) {
            String rollbackResult = rollback(orderId);
            log.warn("[订单技能] orderId={}, status=FAILED, reason={}, rollback={}",
                    orderId, exception.getMessage(), rollbackResult);
            return "订单处理失败：" + exception.getMessage()
                    + "；已完成步骤：" + (completedSteps.isEmpty() ? "无" : String.join("；", completedSteps))
                    + "；回滚结果：" + rollbackResult;
        }
    }

    private void requireContains(String result, String successMarker, String failureMessage) {
        if (result == null || !result.contains(successMarker)) {
            throw new IllegalStateException(failureMessage + "，工具返回：" + result);
        }
    }

    private String rollback(String orderId) {
        try {
            return orderTools.rollbackOrder(orderId);
        } catch (Exception rollbackException) {
            return "回滚失败：" + rollbackException.getMessage();
        }
    }

    private void logStep(String orderId, int step, String tool, String result) {
        log.info("[订单技能] orderId={}, step={}, tool={}, result={}", orderId, step, tool, result);
    }
}
