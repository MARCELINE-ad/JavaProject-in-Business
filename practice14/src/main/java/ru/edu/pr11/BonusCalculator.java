package ru.edu.pr11; 

public class BonusCalculator {
    public static final double MAX_BONUS = 20_000.0;

    public double calculate(EmployeePerformance p) {
        if (p == null) throw new IllegalArgumentException("Performance is required");
        if (!Double.isFinite(p.salary()) || p.salary() < 0) {
            throw new IllegalArgumentException("R2: salary must be finite and >= 0");
        }
        if (!Double.isFinite(p.kpiPercent()) || p.kpiPercent() < 0 || p.kpiPercent() > 100) {
            throw new IllegalArgumentException("R2: KPI must be between 0 and 100");
        }
        if (p.rating() < 1 || p.rating() > 5) {
            throw new IllegalArgumentException("R2: rating must be between 1 and 5");
        }
        if (p.years() < 0) throw new IllegalArgumentException("R2: years must be >= 0");

        double rate = p.kpiPercent() >= 80 ? 0.15 : 0.05;
        if (p.rating() == 5) rate += 0.05;
        if (p.years() > 5) rate += 0.02;
        return Math.min(MAX_BONUS, p.salary() * rate);
    }
}
