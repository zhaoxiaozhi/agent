package com.example.chatagent.config;

import dev.langchain4j.skills.Skill;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderSkillConfigurationTests {

    @Test
    void loadsOrderSkillFromClasspathMarkdown() {
        Skill skill = new OrderSkillConfiguration().orderProcessingSkill();

        assertThat(skill.name()).isEqualTo("order-processing");
        assertThat(skill.description()).contains("失败时回滚");
        assertThat(skill.content())
                .contains("validateOrder(orderId)")
                .contains("reserveInventory(orderId)")
                .contains("chargePayment(orderId, amount)")
                .contains("sendConfirmationEmail(orderId, email)")
                .contains("rollbackOrder(orderId)");
    }
}
