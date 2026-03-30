package com.project.ecommerce.service;

import com.project.ecommerce.audit.AuditLogger;
import com.project.ecommerce.model.Payment;
import com.project.ecommerce.util.Constants;
import com.project.ecommerce.util.IdGenerator;

import java.util.Random;

/**
 * Task 6: Payment Simulation
 * Task 18: Failure Injection System
 */
public class PaymentService {
    private static final PaymentService INSTANCE = new PaymentService();
    private final AuditLogger auditLogger = AuditLogger.getInstance();
    private final Random random = new Random();

    private boolean failureInjectionEnabled = false;

    private PaymentService() {}

    public static PaymentService getInstance() { return INSTANCE; }

    /**
     * Simulates payment — may randomly fail based on probability
     */
    public Payment processPayment(String orderId, double amount) {
        String paymentId = IdGenerator.generatePaymentId();
        boolean willFail = false;
        String failureReason = null;

        // Task 18: Failure injection
        if (failureInjectionEnabled) {
            willFail = random.nextDouble() < 0.7; // 70% failure in injection mode
            if (willFail) failureReason = "[INJECTED FAILURE] Simulated payment gateway error";
        } else {
            // Task 6: Normal random failure ~30%
            willFail = random.nextDouble() < Constants.PAYMENT_FAILURE_PROBABILITY;
            if (willFail) failureReason = "Payment gateway declined the transaction";
        }

        Payment payment = new Payment(paymentId, orderId, amount, !willFail, failureReason);

        if (payment.isSuccess()) {
            auditLogger.log("Payment SUCCESS | " + paymentId + " | orderId=" + orderId + " | amount=₹" + amount);
            System.out.println("  [PAYMENT] ✓ Payment successful! Payment ID: " + paymentId);
        } else {
            auditLogger.log("Payment FAILED | " + paymentId + " | orderId=" + orderId + " | reason=" + failureReason);
            System.out.println("  [PAYMENT] ❌ Payment failed: " + failureReason);
        }

        return payment;
    }

    public void setFailureInjectionEnabled(boolean enabled) {
        this.failureInjectionEnabled = enabled;
        System.out.println("  [FAILURE INJECTION] Mode " + (enabled ? "ENABLED ⚡" : "DISABLED"));
    }

    public boolean isFailureInjectionEnabled() {
        return failureInjectionEnabled;
    }
}
