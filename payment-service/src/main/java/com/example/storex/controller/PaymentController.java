package com.example.storex.controller;

import com.example.storex.model.dto.PaymentRequestDto;
import com.example.storex.model.dto.PaymentResponseDto;
import com.example.storex.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping({"/api/payments", "/", ""})
@RequiredArgsConstructor
public class PaymentController {

    private static final Logger paymentLogger = LoggerFactory.getLogger("com.storex.payment");

    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<List<PaymentResponseDto>> getAllPayments() {
        paymentLogger.info("Received request to fetch all payments");
        paymentLogger.debug("[DEBUG] Fetching all payments from PaymentService (package com.storex.payment)");
        log.debug("[DEBUG] PaymentController#getAllPayments invoked");
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponseDto> getPaymentById(@PathVariable Long id) {
        paymentLogger.info("Received request to fetch payment id={}", id);
        paymentLogger.debug("[DEBUG] Fetching payment details for id={}", id);
        log.debug("[DEBUG] PaymentController#getPaymentById invoked with id={}", id);
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }

    @PostMapping
    public ResponseEntity<PaymentResponseDto> createPayment(@Valid @RequestBody PaymentRequestDto requestDto) {
        paymentLogger.info("Received request to create payment for orderId={}", requestDto.getOrderId());
        paymentLogger.debug("[DEBUG] Creating payment payload: orderId={}, amount={}, method={}",
                requestDto.getOrderId(), requestDto.getAmount(), requestDto.getPaymentMethod());
        log.debug("[DEBUG] PaymentController#createPayment invoked");
        PaymentResponseDto created = paymentService.createPayment(requestDto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PaymentResponseDto> updatePayment(
            @PathVariable Long id,
            @Valid @RequestBody PaymentRequestDto requestDto) {
        PaymentResponseDto updated = paymentService.updatePayment(id, requestDto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePayment(@PathVariable Long id) {
        paymentService.deletePayment(id);
        return ResponseEntity.noContent().build();
    }
}
