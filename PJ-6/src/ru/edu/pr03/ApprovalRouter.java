package ru.edu.pr03;

public class ApprovalRouter {
    public static final long FINANCE_LIMIT = 500_000L;

    public ApprovalRoute route(long amount, boolean urgent,
                               RiskLevel risk, boolean containsPersonalData) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0, got " + amount);
        }
        if (risk == null) {
            throw new IllegalArgumentException("risk is null");
        }

        if (requiresSecurityReview(containsPersonalData)) {
            return ApprovalRoute.SECURITY_REVIEW;
        }
        // R2 is narrowed so that the following variant rule is reachable.
        if (requiresDirectorReview(urgent, risk)) {
            return ApprovalRoute.DIRECTOR_REVIEW;
        }
        // Variant 9: priority between the refined R2 and R3.
        if (addUrgentDirectorFlag(urgent, risk)) {
            return ApprovalRoute.URGENT_DIRECTOR;
        }
        if (requiresFinanceReview(amount)) {
            return ApprovalRoute.FINANCE_REVIEW;
        }
        if (requiresFastTrack(amount, urgent)) {
            return ApprovalRoute.FAST_TRACK;
        }
        return ApprovalRoute.STANDARD;
    }

    public boolean addUrgentDirectorFlag(boolean urgent, RiskLevel risk) {
        return urgent && risk == RiskLevel.HIGH;
    }

    private boolean requiresSecurityReview(boolean containsPersonalData) {
        return containsPersonalData;
    }

    private boolean requiresDirectorReview(boolean urgent, RiskLevel risk) {
        return risk == RiskLevel.HIGH && !urgent;
    }

    private boolean requiresFinanceReview(long amount) {
        return amount >= FINANCE_LIMIT;
    }

    private boolean requiresFastTrack(long amount, boolean urgent) {
        return urgent && amount < FINANCE_LIMIT;
    }
}
