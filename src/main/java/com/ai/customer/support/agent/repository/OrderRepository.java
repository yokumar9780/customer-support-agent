package com.ai.customer.support.agent.repository;

import com.ai.customer.support.agent.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findByCustomerNameIgnoreCase(String customerName);
}
