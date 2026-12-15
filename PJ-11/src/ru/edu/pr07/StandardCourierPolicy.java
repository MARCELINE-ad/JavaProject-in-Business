package ru.edu.pr07;

/** Обычная курьерская доставка: до 20 кг, минимум 500 рублей. */
public class StandardCourierPolicy implements DeliveryPolicy {
    @Override
    public boolean supports(DeliveryRequest r) {
        return r != null && r.type() == DeliveryType.STANDARD && r.weightKg() <= 20;
    }

    @Override
    public double calculateCost(DeliveryRequest r) {
        return Math.max(500.0, r.distanceKm() * 50.0);
    }
}
