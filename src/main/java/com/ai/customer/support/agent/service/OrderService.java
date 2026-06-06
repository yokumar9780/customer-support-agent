package com.ai.customer.support.agent.service;

import com.ai.customer.support.agent.model.Order;
import com.ai.customer.support.agent.model.OrderStatus;
import com.ai.customer.support.agent.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;

    public Optional<Order> findById(String id) {
        log.debug("[SERVICE] findById | input: id={}", id);
        Optional<Order> result = orderRepository.findById(UUID.fromString(id));
        log.debug("[SERVICE] findById | output: {}", result.isPresent() ? "found" : "not found");
        return result;
    }

    public List<Order> findByCustomerName(String customerName) {
        log.debug("[SERVICE] findByCustomerName | input: customerName={}", customerName);
        List<Order> results = orderRepository.findByCustomerNameIgnoreCase(customerName);
        log.debug("[SERVICE] findByCustomerName | output: {} order(s) found", results.size());
        return results;
    }

    @Transactional
    public RefundResult processRefund(String orderId) {
        log.debug("[SERVICE] processRefund | input: orderId={}", orderId);
        Optional<Order> optionalOrder = orderRepository.findById(UUID.fromString(orderId));
        if (optionalOrder.isEmpty()) {
            log.warn("[SERVICE] processRefund | order not found: {}", orderId);
            return new RefundResult(false, "Order not found: " + orderId);
        }

        Order order = optionalOrder.get();
        if (order.getStatus() != OrderStatus.DELIVERED) {
            log.warn("[SERVICE] processRefund | invalid status for refund: orderId={}, status={}", orderId, order.getStatus());
            return new RefundResult(false, "Only delivered orders can be refunded. Current status: " + order.getStatus());
        }
        if (order.isRefunded()) {
            log.warn("[SERVICE] processRefund | already refunded: orderId={}", orderId);
            return new RefundResult(false, "Order has already been refunded.");
        }

        order.setRefunded(true);
        orderRepository.save(order);
        log.info("[SERVICE] processRefund | refund successful: orderId={}, amount={}", orderId, order.getAmount());
        return new RefundResult(true, "Refund processed successfully for order " + orderId + ". Amount: $" + order.getAmount());
    }

    public record RefundResult(boolean success, String message) {}
}
