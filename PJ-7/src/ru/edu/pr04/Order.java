package ru.edu.pr04;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

public class Order {
    private final Employee employee;
    private final List<OrderItem> items = new ArrayList<>();
    private OrderStatus status = OrderStatus.DRAFT;

    public Order(Employee employee) {
        this.employee = Objects.requireNonNull(employee, "employee is null");
    }

    public void addProduct(Product product, int quantity) {
        ensureDraft();
        OrderItem candidate = new OrderItem(product, quantity);
        for (OrderItem item : items) {
            if (item.getProduct().getId().equals(product.getId())) {
                item.increase(quantity);
                return;
            }
        }
        items.add(candidate);
    }

    public void removeProduct(String productId) {
        ensureDraft();
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("productId is null or blank");
        }
        Iterator<OrderItem> iterator = items.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getProduct().getId().equals(productId)) {
                iterator.remove();
                return;
            }
        }
    }

    public double total() {
        double sum = 0.0;
        for (OrderItem item : items) {
            sum += item.getLineTotal();
        }
        // Variant 9: round the complete sum once, preserving the double signature.
        return Math.round(sum);
    }

    public void confirm() {
        ensureDraft();
        if (items.isEmpty()) {
            throw new IllegalStateException("order is empty");
        }
        status = OrderStatus.CONFIRMED;
    }

    public List<OrderItem> getItems() {
        // List.copyOf alone is shallow; detach mutable OrderItem objects as well.
        List<OrderItem> snapshot = new ArrayList<>();
        for (OrderItem item : items) {
            snapshot.add(new OrderItem(item.getProduct(), item.getQuantity()));
        }
        return List.copyOf(snapshot);
    }

    public OrderStatus getStatus() { return status; }
    public Employee getEmployee() { return employee; }

    private void ensureDraft() {
        if (status != OrderStatus.DRAFT) {
            throw new IllegalStateException("order is confirmed");
        }
    }
}
