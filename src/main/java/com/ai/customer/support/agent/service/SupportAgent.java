package com.ai.customer.support.agent.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupportAgent {

    private final ChatClient chatClient;

    public String chat(String message) {
        log.info("[AGENT] Chat request received | input: \"{}\"", message);
        long startTime = System.currentTimeMillis();

        String response = chatClient.prompt().user(message).call().content();

        long duration = System.currentTimeMillis() - startTime;
        log.info("[AGENT] Chat response generated | duration={}ms | output: \"{}\"",
            duration, truncate(response, 200));
        return response;
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return "null";
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "... [truncated]";
    }
}
