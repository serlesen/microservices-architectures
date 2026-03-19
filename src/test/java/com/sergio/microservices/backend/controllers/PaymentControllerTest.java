package com.sergio.microservices.backend.controllers;

import tools.jackson.databind.ObjectMapper;
import com.sergio.microservices.backend.dtos.CreatePaymentRequest;
import com.sergio.microservices.backend.dtos.PaymentDTO;
import com.sergio.microservices.backend.entities.Payment;
import com.sergio.microservices.backend.services.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
@Import(JacksonAutoConfiguration.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PaymentService paymentService;

    private final PaymentDTO paymentDTO = new PaymentDTO(1L, 1L, new BigDecimal("1999.98"), Payment.Status.COMPLETED, "CREDIT_CARD", LocalDateTime.of(2026, 3, 19, 10, 0));

    @Test
    void create_shouldReturn201WithPayment() throws Exception {
        CreatePaymentRequest request = new CreatePaymentRequest(1L, "CREDIT_CARD");
        when(paymentService.create(any())).thenReturn(paymentDTO);

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.paymentMethod").value("CREDIT_CARD"));
    }

    @Test
    void create_whenOrderNotFound_shouldReturn400() throws Exception {
        when(paymentService.create(any())).thenThrow(new IllegalArgumentException("Order not found"));

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreatePaymentRequest(99L, "CREDIT_CARD"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAll_shouldReturn200WithList() throws Exception {
        when(paymentService.findAll()).thenReturn(List.of(paymentDTO));

        mockMvc.perform(get("/api/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].paymentMethod").value("CREDIT_CARD"));
    }

    @Test
    void findById_whenExists_shouldReturn200() throws Exception {
        when(paymentService.findById(1L)).thenReturn(Optional.of(paymentDTO));

        mockMvc.perform(get("/api/payments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void findById_whenNotExists_shouldReturn404() throws Exception {
        when(paymentService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/payments/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_whenExists_shouldReturn204() throws Exception {
        when(paymentService.delete(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/payments/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_whenNotExists_shouldReturn404() throws Exception {
        when(paymentService.delete(99L)).thenReturn(false);

        mockMvc.perform(delete("/api/payments/99"))
                .andExpect(status().isNotFound());
    }
}
