package com.example.micrometer.service;

import com.example.micrometer.model.Order;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.observation.annotation.Observed;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class OrderService {

    private final MeterRegistry meterRegistry;
    private final List<Order> orders = new ArrayList<>();
    private final AtomicInteger orderIdCounter = new AtomicInteger(1);

    private final AtomicInteger pendingOrdersCount = new AtomicInteger(0);

    public OrderService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        meterRegistry.gauge("orders.pending.count", pendingOrdersCount);
    }

    @Timed(value = "orders.create.time",
            description = "Time to create an order",
            percentiles = {0.5, 0.95, 0.99})
    public Order createOrder(Order order) {
        try {
            Thread.sleep((long) (Math.random() * 500));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        order.setId((long) orderIdCounter.getAndIncrement());
        order.setStatus("PENDING");
        orders.add(order);
        pendingOrdersCount.incrementAndGet();

        // Ejemplo Punto 5: Métrica personalizada - COUNTER
        Counter.builder("orders.created")
                .description("Total orders created")
                .tag("product", order.getProductName())
                .register(meterRegistry)
                .increment();

        return order;
    }

    @Counted(value = "orders.processed.count",
            description = "Number of orders processed")
    public Order processOrder(Long orderId) {
        Order order = findOrderById(orderId);

        if (order != null) {
            Timer.Sample sample = Timer.start(meterRegistry);

            try {
                // Simular procesamiento
                Thread.sleep((long) (Math.random() * 1000));
                order.setStatus("PROCESSED");
                pendingOrdersCount.decrementAndGet();

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                order.setStatus("FAILED");

                meterRegistry.counter("orders.processing.errors",
                        "reason", "interrupted").increment();
            } finally {
                sample.stop(meterRegistry.timer("orders.processing.duration",
                        "status", order.getStatus()));
            }
        }

        return order;
    }

    @Observed(name = "orders.search",
            contextualName = "search-order-by-id",
            lowCardinalityKeyValues = {"operation", "read"})
    public Order findOrderById(Long id) {
        return orders.stream()
                .filter(o -> o.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public List<Order> getAllOrders() {
        return new ArrayList<>(orders);
    }

    public void generateSampleMetrics() {
        meterRegistry.summary("orders.total.value")
                .record(orders.stream().mapToDouble(Order::getPrice).sum());
    }
}