package ru.edu.pr07;

/** Вариант 9А: новый способ доставки, без лимита веса и минимального тарифа. */
public class ScheduledPolicy implements DeliveryPolicy {
    @Override
    public boolean supports(DeliveryRequest r) {
        return true;
    }

    @Override
    public double calculateCost(DeliveryRequest r) {
        return r.distanceKm() * 40.0;
    }
}
