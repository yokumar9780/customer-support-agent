package com.ai.customer.support.agent.model;

public record OrderDto(String id, String customerName, String status, double amount, boolean refunded) {

    public static OrderDto from(Order order) {
        return new OrderDto(
            order.getId().toString(),
            order.getCustomerName(),
            order.getStatus().name(),
            order.getAmount().doubleValue(),
            order.isRefunded()
        );
    }
}
