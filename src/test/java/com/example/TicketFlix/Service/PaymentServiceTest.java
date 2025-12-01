package com.example.TicketFlix.service;

import com.example.TicketFlix.entrydtos.PaymentRequestDTO;
import com.example.TicketFlix.entrydtos.TicketEntryDTO;
import com.example.TicketFlix.kafka.KafkaProducerService;
import com.example.TicketFlix.models.Payment;
import com.example.TicketFlix.models.User;
import com.example.TicketFlix.repository.PaymentRepository;
import com.example.TicketFlix.repository.UserRepository;
import com.example.TicketFlix.response.PaymentResponseDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private KafkaProducerService kafkaProducerService;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void processPayment_NewRequest_Success() throws Exception {
        // Arrange
        PaymentRequestDTO request = new PaymentRequestDTO();
        request.setUserId(1);
        request.setAmount(100.0);
        request.setPaymentMethod("CREDIT_CARD");
        request.setIdempotencyKey("key-123");
        TicketEntryDTO ticketEntryDTO = new TicketEntryDTO();
        ticketEntryDTO.setShowId(1);
        ticketEntryDTO.setRequestedSeats(Collections.singletonList("A1"));
        request.setTicketEntryDTO(ticketEntryDTO);

        User user = new User();
        user.setId(1);

        when(userRepository.findById(1)).thenReturn(Optional.of(user));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);
        when(paymentRepository.findByIdempotencyKey("key-123")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(1);
            return p;
        });

        // Act
        PaymentResponseDTO response = paymentService.processPayment(request);

        // Assert
        assertNotNull(response);
        assertEquals("PENDING", response.getStatus());
        assertEquals("key-123", response.getIdempotencyKey());
        verify(kafkaProducerService, times(1)).publishPaymentRequest(eq(request), anyString(), eq("key-123"));
    }

    @Test
    void processPayment_Idempotency_CachedResponse() throws Exception {
        // Arrange
        PaymentRequestDTO request = new PaymentRequestDTO();
        request.setUserId(1);
        request.setAmount(100.0);
        request.setPaymentMethod("CREDIT_CARD");
        request.setIdempotencyKey("key-123");
        // Ensure payload matches hash generation logic
        TicketEntryDTO ticketEntryDTO = new TicketEntryDTO();
        ticketEntryDTO.setShowId(1);
        ticketEntryDTO.setRequestedSeats(Collections.singletonList("A1"));
        request.setTicketEntryDTO(ticketEntryDTO);

        PaymentResponseDTO cachedResponse = PaymentResponseDTO.builder()
                .paymentId("pay-1")
                .status("SUCCESS")
                .build();

        String expectedHash = generateHash(request);

        Payment existingPayment = new Payment();
        existingPayment.setPaymentId("pay-1");
        existingPayment.setIdempotencyKey("key-123");
        existingPayment.setPayloadHash(expectedHash);
        existingPayment.setStatus(Payment.PaymentStatus.SUCCESS);
        existingPayment.setAmount(100.0);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("payment::idempotency::key-123")).thenReturn(null); // Cache miss
        when(paymentRepository.findByIdempotencyKey("key-123")).thenReturn(Optional.of(existingPayment));

        // Act
        PaymentResponseDTO response = paymentService.processPayment(request);

        // Assert
        assertEquals("SUCCESS", response.getStatus());
        assertEquals("pay-1", response.getPaymentId());
        verify(kafkaProducerService, never()).publishPaymentRequest(any(), any(), any());
    }

    @Test
    void processPayment_Idempotency_HashMismatch() {
        // Arrange
        PaymentRequestDTO request = new PaymentRequestDTO();
        request.setUserId(1);
        request.setAmount(100.0);
        request.setPaymentMethod("CREDIT_CARD");
        request.setIdempotencyKey("key-123");

        Payment existingPayment = new Payment();
        existingPayment.setIdempotencyKey("key-123");
        existingPayment.setPayloadHash("different-hash");

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("payment::idempotency::key-123")).thenReturn(null);
        when(paymentRepository.findByIdempotencyKey("key-123")).thenReturn(Optional.of(existingPayment));

        // Act & Assert
        Exception exception = assertThrows(Exception.class, () -> paymentService.processPayment(request));
        assertTrue(exception.getMessage().contains("Idempotency key already used with different payment data"));
    }

    // Helper to generate hash for test
    private String generateHash(PaymentRequestDTO request) {
        try {
            String payload = String.format(
                    "userId:%d|amount:%.2f|paymentMethod:%s|showId:%d|seats:%s",
                    request.getUserId(),
                    request.getAmount(),
                    request.getPaymentMethod(),
                    request.getTicketEntryDTO() != null ? request.getTicketEntryDTO().getShowId() : 0,
                    request.getTicketEntryDTO() != null
                            ? String.join(",", request.getTicketEntryDTO().getRequestedSeats())
                            : "");
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1)
                    hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
