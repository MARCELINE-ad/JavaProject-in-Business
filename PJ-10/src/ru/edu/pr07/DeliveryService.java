package ru.edu.pr07;

public class DeliveryService {
    private final DeliveryPolicyFactory factory;

    // Конструктор и тело calculate сохранены из starter_project.
    public DeliveryService(DeliveryPolicyFactory f){factory=f;}

    public double calculate(DeliveryRequest r){ DeliveryPolicy p=factory.get(r.type()); if(!p.supports(r)) throw new IllegalArgumentException("Unsupported delivery"); return p.calculateCost(r); }

    /** Вариант 9Б: пересчитать тот же набор параметров как доставку SCHEDULED. */
    public double addScheduledCost(DeliveryService service, DeliveryRequest request) {
        if (service == null || request == null) {
            throw new IllegalArgumentException("service and request must not be null");
        }
        DeliveryRequest scheduled = new DeliveryRequest(
                DeliveryType.SCHEDULED,
                request.distanceKm(),
                request.weightKg(),
                request.orderAmount());
        return service.calculate(scheduled);
    }
}
