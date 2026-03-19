package com.sergio.microservices.backend.controllers;

import tools.jackson.databind.ObjectMapper;
import com.sergio.microservices.backend.dtos.PlaceOrderRequest;
import com.sergio.microservices.backend.entities.OrderSagaState;
import com.sergio.microservices.backend.entities.SagaStatus;
import com.sergio.microservices.backend.repositories.OrderSagaStateRepository;
import com.sergio.microservices.backend.services.OrderSagaOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SagaController.class)
@Import(JacksonAutoConfiguration.class)
class SagaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderSagaOrchestrator orchestrator;

    @MockitoBean
    private OrderSagaStateRepository sagaStateRepository;

    private final UUID sagaId = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private OrderSagaState completedState() {
        return new OrderSagaState(sagaId, 1L, SagaStatus.ORDER_COMPLETED, null);
    }

    @Test
    void placeOrder_shouldReturn201WithSagaState() throws Exception {
        PlaceOrderRequest request = new PlaceOrderRequest(1L, 2, new BigDecimal("1999.98"), "CREDIT_CARD");
        when(orchestrator.execute(any())).thenReturn(completedState());

        mockMvc.perform(post("/api/sagas/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sagaId").value(sagaId.toString()))
                .andExpect(jsonPath("$.orderId").value(1))
                .andExpect(jsonPath("$.status").value("ORDER_COMPLETED"));
    }

    @Test
    void placeOrder_whenPaymentFails_shouldReturn201WithCompensatedState() throws Exception {
        PlaceOrderRequest request = new PlaceOrderRequest(1L, 2, new BigDecimal("1999.98"), "FAIL");
        OrderSagaState compensated = new OrderSagaState(sagaId, 1L, SagaStatus.COMPENSATED, "Payment declined");
        when(orchestrator.execute(any())).thenReturn(compensated);

        mockMvc.perform(post("/api/sagas/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPENSATED"))
                .andExpect(jsonPath("$.lastError").value("Payment declined"));
    }

    @Test
    void findAll_shouldReturn200WithList() throws Exception {
        when(sagaStateRepository.findAll()).thenReturn(List.of(completedState()));

        mockMvc.perform(get("/api/sagas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("ORDER_COMPLETED"));
    }

    @Test
    void findById_whenExists_shouldReturn200() throws Exception {
        when(sagaStateRepository.findById(sagaId)).thenReturn(Optional.of(completedState()));

        mockMvc.perform(get("/api/sagas/" + sagaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sagaId").value(sagaId.toString()))
                .andExpect(jsonPath("$.orderId").value(1));
    }

    @Test
    void findById_whenNotExists_shouldReturn404() throws Exception {
        when(sagaStateRepository.findById(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/sagas/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
