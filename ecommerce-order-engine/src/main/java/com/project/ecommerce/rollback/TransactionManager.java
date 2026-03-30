package com.project.ecommerce.rollback;

import java.util.ArrayDeque;
import java.util.Deque;

public class TransactionManager {
    private final Deque<RollbackAction> rollbackActions = new ArrayDeque<>();
    private boolean committed = false;

    public void addRollbackAction(String description, Runnable action) {
        rollbackActions.push(new RollbackAction(description, action));
    }

    public void rollback() {
        if (committed) return;
        System.out.println("  [TX] Rolling back " + rollbackActions.size() + " action(s)...");
        while (!rollbackActions.isEmpty()) {
            RollbackAction ra = rollbackActions.pop();
            System.out.println("  [TX] ↩ " + ra.description);
            try { ra.action.run(); } catch (Exception e) {
                System.out.println("  [TX] ⚠ Rollback action failed: " + e.getMessage());
            }
        }
    }

    public void commit() {
        committed = true;
        rollbackActions.clear();
    }

    private record RollbackAction(String description, Runnable action) {}
}
