package com.project.ecommerce.repository;

import com.project.ecommerce.model.Order;
import com.project.ecommerce.model.OrderStatus;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class OrderRepository {
    private static final OrderRepository INSTANCE = new OrderRepository();
    private final Map<String, Order> store = new ConcurrentHashMap<>();
    private final Set<String> usedIdempotencyKeys = ConcurrentHashMap.newKeySet();

    private OrderRepository() {}
    public static OrderRepository getInstance() { return INSTANCE; }

    public void save(Order order) { store.put(order.getOrderId(), order); }
    public Optional<Order> findById(String id) { return Optional.ofNullable(store.get(id)); }
    public List<Order> findAll() { return new ArrayList<>(store.values()); }

    public List<Order> findByStatus(OrderStatus status) {
        return store.values().stream()
                .filter(o -> o.getStatus() == status)
                .collect(Collectors.toList());
    }

    public boolean isIdempotencyKeyUsed(String key) {
        return !usedIdempotencyKeys.add(key);
    }
}
