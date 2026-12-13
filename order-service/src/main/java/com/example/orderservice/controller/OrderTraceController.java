package com.example.orderservice.controller;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/orders")
public class OrderTraceController {

    private final RestClient userServiceClient;

    public OrderTraceController(
            RestClient.Builder restClientBuilder,
            @Value("${services.user.url:http://quickbite-user:8081}") String userServiceUrl
    ) {
        this.userServiceClient = restClientBuilder.baseUrl(userServiceUrl).build();
    }

    @GetMapping("/trace/{userId}")
    public ResponseEntity<Map<String, Object>> traceUserLookup(@PathVariable Long userId) {
        log.info("[TRACE] Order Service received request for userId={}, calling User Service", userId);
        try {
            Object userResponse = userServiceClient.get()
                    .uri("/api/users/{id}", userId)
                    .retrieve()
                    .body(Object.class);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("service", "order-service");
            result.put("traceId", MDC.get("traceId"));
            result.put("spanId", MDC.get("spanId"));
            result.put("userResponse", userResponse);
            return ResponseEntity.ok(result);
        } catch (RestClientResponseException ex) {
            log.error("[TRACE] Order Service failed calling User Service for userId={}: HTTP {}",
                    userId, ex.getStatusCode().value());
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("service", "order-service");
            error.put("traceId", MDC.get("traceId"));
            error.put("spanId", MDC.get("spanId"));
            error.put("error", ex.getResponseBodyAsString());
            return ResponseEntity.status(ex.getStatusCode()).body(error);
        }
    }
}
