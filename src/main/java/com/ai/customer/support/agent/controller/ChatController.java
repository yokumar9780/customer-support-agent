package com.ai.customer.support.agent.controller;

import com.ai.customer.support.agent.service.SupportAgent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final SupportAgent agent;

    @PostMapping
    public String chat(@RequestBody String message) {
        log.info("[CONTROLLER] POST /api/chat | request body: \"{}\"", message);
        String response = agent.chat(message);
        log.info("[CONTROLLER] POST /api/chat | response length: {} chars", response != null ? response.length() : 0);
        return response;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleError(Exception ex) {
        log.error("[CONTROLLER] Exception caught: {}", ex.getMessage(), ex);
        if (ex.getMessage() != null && ex.getMessage().contains("Connection refused")) {
            return ResponseEntity.status(503).body("Ollama is not reachable. Ensure it is running: ollama serve");
        }
        return ResponseEntity.internalServerError().body("Error: " + ex.getMessage());
    }
}
