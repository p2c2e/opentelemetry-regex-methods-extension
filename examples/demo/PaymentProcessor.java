package io.github.p2c2e.demo;

public class PaymentProcessor {

    public boolean charge(String account, long amountCents, boolean express) {
        try {
            Thread.sleep(express ? 5 : 20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return amountCents > 0;
    }

    public String refund(String account, double amount) {
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "refund-" + account + "-" + amount;
    }
}
