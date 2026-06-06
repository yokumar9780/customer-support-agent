package com.ai.customer.support.agent.tools;

import com.ai.customer.support.agent.model.OrderDto;
import com.ai.customer.support.agent.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTools {

    private final OrderService orderService;

    @Tool(description = "Get order details by order ID")
    public OrderDto getOrderDetails(@ToolParam(description = "The order ID (UUID format)") String orderId) {
        log.info("[TOOL] getOrderDetails invoked | input: orderId={}", orderId);
        OrderDto result = orderService.findById(orderId)
            .map(OrderDto::from)
            .orElse(null);
        if (result != null) {
            log.info("[TOOL] getOrderDetails completed | output: order found [id={}, customer={}, status={}, amount={}]",
                result.id(), result.customerName(), result.status(), result.amount());
        } else {
            log.warn("[TOOL] getOrderDetails completed | output: no order found for orderId={}", orderId);
        }
        return result;
    }

    @Tool(description = "Get all orders for a customer by their name")
    public List<OrderDto> getOrdersByCustomer(@ToolParam(description = "The customer name") String customerName) {
        log.info("[TOOL] getOrdersByCustomer invoked | input: customerName={}", customerName);
        List<OrderDto> results = orderService.findByCustomerName(customerName).stream()
            .map(OrderDto::from)
            .toList();
        log.info("[TOOL] getOrdersByCustomer completed | output: {} order(s) found for customer={}",
            results.size(), customerName);
        results.forEach(order -> log.debug("[TOOL] getOrdersByCustomer | order: [id={}, status={}, amount={}]",
            order.id(), order.status(), order.amount()));
        return results;
    }

    @Tool(description = "Process a refund for a delivered order. Only delivered orders that have not already been refunded can be refunded.")
    public OrderService.RefundResult processRefund(@ToolParam(description = "The order ID to refund") String orderId) {
        log.info("[TOOL] processRefund invoked | input: orderId={}", orderId);
        OrderService.RefundResult result = orderService.processRefund(orderId);
        if (result.success()) {
            log.info("[TOOL] processRefund completed | output: SUCCESS - {}", result.message());
        } else {
            log.warn("[TOOL] processRefund completed | output: FAILED - {}", result.message());
        }
        return result;
    }
}
