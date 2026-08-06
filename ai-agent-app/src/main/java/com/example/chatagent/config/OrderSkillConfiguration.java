package com.example.chatagent.config;

import dev.langchain4j.skills.Skill;
import dev.langchain4j.skills.Skills;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OrderSkillConfiguration {

    public static final String SKILL_NAME = "order-processing";

    @Bean
    Skill orderProcessingSkill() {
        return Skill.builder()
                .name(SKILL_NAME)
                .description("按固定事务流程校验订单、预留库存、扣款并发送确认邮件，失败时回滚")
                .content("""
                        你是订单处理专家。你只能调用一次 processOrder(orderId, amount, email) 完成订单处理，
                        不得绕过 processOrder 自行调用或模拟任何底层步骤。

                        processOrder 会在 Java 代码内部严格串行执行以下流程：
                        1. 调用 validateOrder(orderId) 检查订单状态。
                           - 只允许继续处理状态为 "NEW" 的订单。
                        2. 调用 reserveInventory(orderId) 预留库存。
                           - 必须明确返回成功才能继续。
                        3. 确认 amount > 0，然后调用 chargePayment(orderId, amount) 扣款。
                        4. 调用 sendConfirmationEmail(orderId, email) 发送确认邮件。
                        5. 任意步骤失败时，立即调用 rollbackOrder(orderId) 并终止，不执行任何后续步骤。

                        强制规则：
                        - 收到 processOrder 的返回结果后，必须原样依据结果报告成功或失败，不得改写执行状态。
                        - 金额必须大于 0，只允许处理状态为 "NEW" 的订单。
                        """)
                .build();
    }

    @Bean
    Skills orderProcessingSkills(Skill orderProcessingSkill) {
        return Skills.from(orderProcessingSkill);
    }
}
