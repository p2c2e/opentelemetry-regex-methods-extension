package io.github.p2c2e.demo;

public class OrderService {

    private final PaymentProcessor payments = new PaymentProcessor();

    public String placeOrder(String customer, int quantity, double unitPrice) {
        long amountCents = Math.round(unitPrice * quantity * 100);
        boolean authOk = payments.charge(customer, amountCents, false);
        return authOk ? "ACCEPTED" : "DECLINED";
    }

    public String cancelOrder(String customer, double refundAmount, Object metadata) {
        // metadata is deliberately a non-built-in type; it should be skipped in attribute capture.
        String receipt = payments.refund(customer, refundAmount);
        return "CANCELLED:" + receipt + " (meta=" + metadata + ")";
    }
}
