package com.example.chatagent;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "agent.rag-enabled=false")
class ChatAgentApplicationTests {

    @Test
    void contextLoads() {
    }
}
