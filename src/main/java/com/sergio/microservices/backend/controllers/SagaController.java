package com.sergio.microservices.backend.controllers;

import com.sergio.microservices.backend.dtos.PlaceOrderRequest;
import com.sergio.microservices.backend.dtos.SagaStateDTO;
import com.sergio.microservices.backend.entities.OrderSagaState;
import com.sergio.microservices.backend.repositories.OrderSagaStateRepository;
import com.sergio.microservices.backend.services.OrderSagaOrchestrator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sagas")
public class SagaController {

    private final OrderSagaOrchestrator orchestrator;
    private final OrderSagaStateRepository sagaStateRepository;

    public SagaController(OrderSagaOrchestrator orchestrator, OrderSagaStateRepository sagaStateRepository) {
        this.orchestrator = orchestrator;
        this.sagaStateRepository = sagaStateRepository;
    }

    @PostMapping("/orders")
    public ResponseEntity<SagaStateDTO> placeOrder(@RequestBody PlaceOrderRequest request) {
        OrderSagaState state = orchestrator.execute(request);
        return ResponseEntity.status(201).body(toDTO(state));
    }

    @GetMapping
    public ResponseEntity<List<SagaStateDTO>> findAll() {
        return ResponseEntity.ok(sagaStateRepository.findAll().stream().map(this::toDTO).toList());
    }

    @GetMapping("/{sagaId}")
    public ResponseEntity<SagaStateDTO> findById(@PathVariable UUID sagaId) {
        return sagaStateRepository.findById(sagaId)
                .map(state -> ResponseEntity.ok(toDTO(state)))
                .orElse(ResponseEntity.notFound().build());
    }

    private SagaStateDTO toDTO(OrderSagaState state) {
        return new SagaStateDTO(state.getSagaId(), state.getOrderId(), state.getStatus(), state.getLastError());
    }
}
