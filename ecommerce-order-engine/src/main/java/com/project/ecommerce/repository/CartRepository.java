package com.project.ecommerce.repository;

import com.project.ecommerce.model.Cart;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CartRepository {
    private static final CartRepository INSTANCE = new CartRepository();
    private final Map<String, Cart> store = new ConcurrentHashMap<>();

    private CartRepository() {}
    public static CartRepository getInstance() { return INSTANCE; }

    public Cart getOrCreateCart(String userId) {
        return store.computeIfAbsent(userId, Cart::new);
    }

    public void save(Cart cart) { store.put(cart.getUserId(), cart); }
}
