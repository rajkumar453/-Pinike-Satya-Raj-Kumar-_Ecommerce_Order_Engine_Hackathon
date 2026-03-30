package com.project.ecommerce.repository;

import com.project.ecommerce.model.Product;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ProductRepository {
    private static final ProductRepository INSTANCE = new ProductRepository();
    private final Map<String, Product> store = new ConcurrentHashMap<>();

    private ProductRepository() {}
    public static ProductRepository getInstance() { return INSTANCE; }

    public void save(Product product) { store.put(product.getId(), product); }
    public Optional<Product> findById(String id) { return Optional.ofNullable(store.get(id)); }
    public Collection<Product> findAll() { return store.values(); }
    public boolean exists(String id) { return store.containsKey(id); }
}
