package com.project.ecommerce.state;

import com.project.ecommerce.model.Order;
import com.project.ecommerce.model.OrderStatus;

import java.util.Map;
import java.util.Set;

public class OrderStateMachine {
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
        OrderStatus.CREATED,         Set.of(OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED, OrderStatus.FAILED),
        OrderStatus.PENDING_PAYMENT, Set.of(OrderStatus.PAID, OrderStatus.FAILED, OrderStatus.CANCELLED),
        OrderStatus.PAID,            Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
        OrderStatus.SHIPPED,         Set.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED),
        OrderStatus.DELIVERED,       Set.of(),
        OrderStatus.FAILED,          Set.of(),
        OrderStatus.CANCELLED,       Set.of()
    );

    public static boolean canTransition(OrderStatus from, OrderStatus to) {
        Set<OrderStatus> allowed = TRANSITIONS.getOrDefault(from, Set.of());
        return allowed.contains(to);
    }

    public static boolean transition(Order order, OrderStatus newStatus) {
        if (!canTransition(order.getStatus(), newStatus)) {
            System.out.printf("  [STATE] ❌ Invalid transition: %s → %s%n", order.getStatus(), newStatus);
            return false;
        }
        System.out.printf("  [STATE] %s → %s%n", order.getStatus(), newStatus);
        order.setStatus(newStatus);
        return true;
    }

    public static void printValidTransitions(OrderStatus from) {
        Set<OrderStatus> valid = TRANSITIONS.getOrDefault(from, Set.of());
        System.out.println("  [STATE] Valid transitions from " + from + ": " + valid);
    }
}
