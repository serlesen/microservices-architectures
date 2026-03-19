package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.dtos.CreatePaymentRequest;
import com.sergio.microservices.backend.dtos.PaymentDTO;
import com.sergio.microservices.backend.entities.Order;
import com.sergio.microservices.backend.entities.Payment;
import com.sergio.microservices.backend.repositories.OrderRepository;
import com.sergio.microservices.backend.repositories.PaymentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;

    public PaymentService(PaymentRepository paymentRepository, OrderRepository orderRepository) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
    }

    public void charge(Long orderId, java.math.BigDecimal amount, String paymentMethod) {
        if ("FAIL".equalsIgnoreCase(paymentMethod)) {
            throw new IllegalStateException("Payment declined for order: " + orderId);
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        Payment payment = new Payment(null, order.getId(), amount, Payment.Status.COMPLETED, paymentMethod, java.time.LocalDateTime.now());
        paymentRepository.save(payment);
        order.setStatus(Order.Status.CONFIRMED);
        orderRepository.save(order);
    }

    public PaymentDTO create(CreatePaymentRequest request) {
        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + request.orderId()));

        Payment payment = new Payment(null, order.getId(), order.getTotalPrice(), Payment.Status.COMPLETED, request.paymentMethod(), LocalDateTime.now());
        Payment saved = paymentRepository.save(payment);

        order.setStatus(Order.Status.CONFIRMED);
        orderRepository.save(order);

        return toDTO(saved);
    }

    public Optional<PaymentDTO> findById(Long id) {
        return paymentRepository.findById(id).map(this::toDTO);
    }

    public List<PaymentDTO> findAll() {
        return paymentRepository.findAll().stream().map(this::toDTO).toList();
    }

    public boolean delete(Long id) {
        if (paymentRepository.findById(id).isEmpty()) return false;
        paymentRepository.deleteById(id);
        return true;
    }

    private PaymentDTO toDTO(Payment payment) {
        return new PaymentDTO(payment.getId(), payment.getOrderId(), payment.getAmount(), payment.getStatus(), payment.getPaymentMethod(), payment.getCreatedAt());
    }
}
