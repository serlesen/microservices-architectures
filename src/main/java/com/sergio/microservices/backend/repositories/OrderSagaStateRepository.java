package com.sergio.microservices.backend.repositories;

import com.sergio.microservices.backend.entities.OrderSagaState;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class OrderSagaStateRepository {

    private final Map<UUID, OrderSagaState> store = new ConcurrentHashMap<>();

    public OrderSagaState save(OrderSagaState state) {
        store.put(state.getSagaId(), state);
        return state;
    }

    public Optional<OrderSagaState> findById(UUID sagaId) {
        return Optional.ofNullable(store.get(sagaId));
    }

    public List<OrderSagaState> findAll() {
        return new ArrayList<>(store.values());
    }
}
