package com.sergio.microservices.backend.controllers;

import tools.jackson.databind.ObjectMapper;
import com.sergio.microservices.backend.dtos.CreateOrderRequest;
import com.sergio.microservices.backend.dtos.OrderDTO;
import com.sergio.microservices.backend.entities.Order;
import com.sergio.microservices.backend.services.OrderService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
@Import(JacksonAutoConfiguration.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderService orderService;

    private final OrderDTO orderDTO = new OrderDTO(1L, 1L, 2, new BigDecimal("1999.98"), Order.Status.PENDING, LocalDateTime.of(2026, 3, 19, 10, 0));

    @Test
    void create_shouldReturn201WithOrder() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(1L, 2);
        when(orderService.create(any())).thenReturn(orderDTO);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void create_whenInvalidRequest_shouldReturn400() throws Exception {
        when(orderService.create(any())).thenThrow(new IllegalArgumentException("Product not found"));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateOrderRequest(99L, 1))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAll_shouldReturn200WithList() throws Exception {
        when(orderService.findAll()).thenReturn(List.of(orderDTO));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    void findById_whenExists_shouldReturn200() throws Exception {
        when(orderService.findById(1L)).thenReturn(Optional.of(orderDTO));

        mockMvc.perform(get("/api/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void findById_whenNotExists_shouldReturn404() throws Exception {
        when(orderService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/orders/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateStatus_whenExists_shouldReturn200() throws Exception {
        OrderDTO confirmed = new OrderDTO(1L, 1L, 2, new BigDecimal("1999.98"), Order.Status.CONFIRMED, LocalDateTime.of(2026, 3, 19, 10, 0));
        when(orderService.updateStatus(eq(1L), eq(Order.Status.CONFIRMED))).thenReturn(Optional.of(confirmed));

        mockMvc.perform(patch("/api/orders/1/status").param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void updateStatus_whenNotExists_shouldReturn404() throws Exception {
        when(orderService.updateStatus(eq(99L), any())).thenReturn(Optional.empty());

        mockMvc.perform(patch("/api/orders/99/status").param("status", "CONFIRMED"))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_whenExists_shouldReturn204() throws Exception {
        when(orderService.delete(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/orders/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_whenNotExists_shouldReturn404() throws Exception {
        when(orderService.delete(99L)).thenReturn(false);

        mockMvc.perform(delete("/api/orders/99"))
                .andExpect(status().isNotFound());
    }
}
