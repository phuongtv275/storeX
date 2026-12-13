package com.example.storex.controller;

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
@RequestMapping("/api/payments")
public class TraceDemoController {

    private final RestClient orderServiceClient;

    public TraceDemoController(
            RestClient.Builder restClientBuilder,
            @Value("${services.order.url:http://quickbite-order:8083}") String orderServiceUrl
    ) {
        this.orderServiceClient = restClientBuilder.baseUrl(orderServiceUrl).build();
    }

    @GetMapping("/trace/{userId}")
    public ResponseEntity<Map<String, Object>> traceOrderAndUser(@PathVariable Long userId) {
        log.info("[TRACE] Payment Service received request for userId={}, forwarding to Order Service", userId);
        try {
            Object orderResponse = orderServiceClient.get()
                    .uri("/api/orders/trace/{userId}", userId)
                    .retrieve()
                    .body(Object.class);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("service", "payment-service");
            result.put("traceId", MDC.get("traceId"));
            result.put("spanId", MDC.get("spanId"));
            result.put("orderResponse", orderResponse);
            return ResponseEntity.ok(result);
        } catch (RestClientResponseException ex) {
            log.error("[TRACE] Payment Service received error from Order Service for userId={}: HTTP {}",
                    userId, ex.getStatusCode().value());
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("service", "payment-service");
            error.put("traceId", MDC.get("traceId"));
            error.put("spanId", MDC.get("spanId"));
            error.put("error", ex.getResponseBodyAsString());
            return ResponseEntity.status(ex.getStatusCode()).body(error);
        }
    }
}
