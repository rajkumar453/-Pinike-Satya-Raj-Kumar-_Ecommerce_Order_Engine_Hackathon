package com.project.ecommerce.concurrency;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public class ProductLockManager {
    private static final ProductLockManager INSTANCE = new ProductLockManager();
    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    private ProductLockManager() {}
    public static ProductLockManager getInstance() { return INSTANCE; }

    public ReentrantLock getLock(String productId) {
        return locks.computeIfAbsent(productId, k -> new ReentrantLock(true));
    }

    public void lock(String productId) { getLock(productId).lock(); }
    public void unlock(String productId) {
        ReentrantLock lock = locks.get(productId);
        if (lock != null && lock.isHeldByCurrentThread()) lock.unlock();
    }
}
