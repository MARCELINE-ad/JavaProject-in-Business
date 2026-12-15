package ru.edu.pr04;

import java.util.Objects;

public class OrderService {
    public Order createOrder(Employee employee) {
        return new Order(employee);
    }

    public long addRoundedTotal(Order order) {
        Objects.requireNonNull(order, "order is null");
        return Math.round(order.total());
    }
}
