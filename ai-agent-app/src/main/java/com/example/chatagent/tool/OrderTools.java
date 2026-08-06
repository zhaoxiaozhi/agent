package com.example.chatagent.tool;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.P;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class OrderTools {

    @Tool("校验订单是否有效，状态必须为NEW")
    public String validateOrder(@P("订单编号") String orderId) {
        return "订单" + orderId + "有效，状态：NEW";
    }

    @Tool("预留库存")
    public String reserveInventory(@P("订单编号") String orderId) {
        return "库存预留成功";
    }

    @Tool("扣款")
    public String chargePayment(@P("订单编号") String orderId,
                                @P("扣款金额，必须大于0") BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("订单金额必须大于0");
        }
        return "扣款成功：" + amount;
    }

    @Tool("发邮件")
    public String sendConfirmationEmail(@P("订单编号") String orderId,
                                        @P("接收确认邮件的邮箱") String email) {
        return "邮件已发送至：" + email;
    }

    @Tool("回滚订单")
    public String rollbackOrder(@P("订单编号") String orderId) {
        return "订单已回滚";
    }

}
