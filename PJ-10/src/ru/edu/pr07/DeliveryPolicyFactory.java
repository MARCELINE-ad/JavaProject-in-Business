package ru.edu.pr07;

/** Фабрика выбирает реализацию; формулы принадлежат классам-политикам. */
public class DeliveryPolicyFactory {
    public DeliveryPolicy get(DeliveryType type) {
        if (type == null) {
            throw new IllegalArgumentException("delivery type is null");
        }
        switch (type) {
            case STANDARD: return new StandardCourierPolicy();
            case EXPRESS: return new ExpressPolicy();
            case PICKUP: return new PickupPolicy();
            case SCHEDULED: return new ScheduledPolicy();
            default: throw new IllegalArgumentException("unknown delivery type: " + type);
        }
    }
}
