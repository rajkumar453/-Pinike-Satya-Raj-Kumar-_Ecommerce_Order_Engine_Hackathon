package com.project.ecommerce.concurrency;

import com.project.ecommerce.model.Product;
import com.project.ecommerce.repository.ProductRepository;

import java.util.Optional;

public class StockReservationManager {
    private static final StockReservationManager INSTANCE = new StockReservationManager();
    private final ProductRepository productRepository = ProductRepository.getInstance();
    private final ProductLockManager lockManager = ProductLockManager.getInstance();

    private StockReservationManager() {}
    public static StockReservationManager getInstance() { return INSTANCE; }

    public boolean reserve(String userId, String productId, int qty) {
        lockManager.lock(productId);
        try {
            Optional<Product> opt = productRepository.findById(productId);
            if (opt.isEmpty()) return false;
            return opt.get().reserveStock(qty);
        } finally {
            lockManager.unlock(productId);
        }
    }

    public boolean confirm(String productId, int qty) {
        lockManager.lock(productId);
        try {
            Optional<Product> opt = productRepository.findById(productId);
            if (opt.isEmpty()) return false;
            opt.get().confirmReservation(qty);
            return true;
        } finally {
            lockManager.unlock(productId);
        }
    }

    public void release(String userId, String productId, int qty) {
        lockManager.lock(productId);
        try {
            productRepository.findById(productId).ifPresent(p -> p.releaseReservation(qty));
        } finally {
            lockManager.unlock(productId);
        }
    }

    public void restore(String productId, int qty) {
        lockManager.lock(productId);
        try {
            productRepository.findById(productId).ifPresent(p -> p.restoreStock(qty));
        } finally {
            lockManager.unlock(productId);
        }
    }
}
