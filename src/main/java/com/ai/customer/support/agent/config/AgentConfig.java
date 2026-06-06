package com.ai.customer.support.agent.config;

import com.ai.customer.support.agent.tools.OrderTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, OrderTools orderTools) {
        return builder
            .defaultSystem("""
                You are a helpful customer support agent for an e-commerce store.
                You can help customers check order status and process refunds for delivered orders.
                Always be polite, professional, and concise.
                When looking up orders, use the available tools rather than guessing.
                """)
            .defaultTools(orderTools)
            .build();
    }
}
