package ru.edu.pr07;

/** Экспресс: до 10 кг, минимум 1000 рублей и 1% суммы заказа. */
public class ExpressPolicy implements DeliveryPolicy {
    @Override
    public boolean supports(DeliveryRequest r) {
        return r != null && r.type() == DeliveryType.EXPRESS && r.weightKg() <= 10;
    }

    @Override
    public double calculateCost(DeliveryRequest r) {
        return Math.max(1000.0, r.distanceKm() * 100.0) + r.orderAmount() * 0.01;
    }
}
