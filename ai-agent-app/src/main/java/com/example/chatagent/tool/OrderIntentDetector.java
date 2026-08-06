package com.example.chatagent.tool;

import org.springframework.stereotype.Component;

@Component
public class OrderIntentDetector {

    public boolean isOrderProcessingRequest(String message) {
        if (message == null || !message.contains("订单")) {
            return false;
        }
        return message.contains("处理")
                || message.contains("提交")
                || message.contains("支付")
                || message.contains("下单")
                || message.contains("预留库存")
                || message.contains("扣款");
    }
}
