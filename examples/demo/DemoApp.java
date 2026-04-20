package io.github.p2c2e.demo;

import java.util.HashMap;
import java.util.Map;

public class DemoApp {

    public static void main(String[] args) throws InterruptedException {
        OrderService svc = new OrderService();

        System.out.println("[demo] placeOrder #1 -> " + svc.placeOrder("alice", 3, 19.99));

        // Second call uses a customer name > 100 chars to demonstrate truncation.
        String longName = "bob-".repeat(40);
        System.out.println("[demo] placeOrder #2 -> " + svc.placeOrder(longName, 1, 5.0));

        // Third call passes a non-built-in metadata object that should be skipped.
        Map<String, Object> meta = new HashMap<>();
        meta.put("reason", "customer-request");
        System.out.println("[demo] cancelOrder     -> " + svc.cancelOrder("carol", 12.34, meta));

        // Give the OTel batch span processor time to flush to the console exporter
        // before the JVM exits.
        Thread.sleep(2500);
    }
}
