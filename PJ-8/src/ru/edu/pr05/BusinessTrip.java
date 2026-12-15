package ru.edu.pr05;

import java.time.Clock;
import java.time.LocalDate;

/** Заявка управляет своим состоянием; проверки выполняются до изменения полей. */
public class BusinessTrip {
    private static final int MIN_REASON_LENGTH = 10;
    private final String id;
    private final LocalDate start;
    private final LocalDate end;
    private final Clock clock;
    private TripStatus status = TripStatus.DRAFT;
    private String rejectionReason;
    private LocalDate submittedDate;

    // Исходная сигнатура TODO 1 сохранена.
    public BusinessTrip(String id, LocalDate start, LocalDate end) {
        this(id, start, end, Clock.systemDefaultZone());
    }

    /** Перегрузка для проверки смены календарного дня без ожидания и reflection. */
    public BusinessTrip(String id, LocalDate start, LocalDate end, Clock clock) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id is null or blank");
        }
        if (start == null || end == null || start.isAfter(end)) {
            throw new IllegalArgumentException("start must be <= end");
        }
        if (clock == null) {
            throw new IllegalArgumentException("clock is null");
        }
        this.id = id;
        this.start = start;
        this.end = end;
        this.clock = clock;
    }

    // TODO 2 выполнен: R3, R4; дата записывается только при успешном submit.
    public void submit() {
        requireStatus(TripStatus.DRAFT, TripStatus.SUBMITTED);
        LocalDate date = LocalDate.now(clock);
        submittedDate = date;
        status = TripStatus.SUBMITTED;
    }

    // TODO 3 выполнен: R5 + вариант 9А, следующий календарный день включён.
    public void approve() {
        requireStatus(TripStatus.SUBMITTED, TripStatus.APPROVED);
        if (!LocalDate.now(clock).isAfter(submittedDate)) {
            throw new IllegalStateException("approve requires at least 1 calendar day after " + submittedDate);
        }
        status = TripStatus.APPROVED;
    }

    // TODO 4 выполнен: R5 проверяется раньше R6, причина сохраняется без изменения.
    public void reject(String reason) {
        requireStatus(TripStatus.SUBMITTED, TripStatus.REJECTED);
        if (reason == null || reason.isBlank() || reason.length() < MIN_REASON_LENGTH) {
            throw new IllegalArgumentException("rejectionReason must be at least 10 characters and not blank");
        }
        rejectionReason = reason;
        status = TripStatus.REJECTED;
    }

    // TODO 5 выполнен: R7.
    public void cancel() {
        if (status != TripStatus.DRAFT && status != TripStatus.SUBMITTED && status != TripStatus.APPROVED) {
            throw transitionError(TripStatus.CANCELLED);
        }
        status = TripStatus.CANCELLED;
    }

    // TODO 6 выполнен: исходная сигнатура complete(LocalDate today) сохранена.
    public void complete(LocalDate today) {
        requireStatus(TripStatus.APPROVED, TripStatus.COMPLETED);
        if (today == null) {
            throw new IllegalArgumentException("today is null");
        }
        if (today.isBefore(end)) {
            throw new IllegalStateException("complete possible only on or after " + end);
        }
        status = TripStatus.COMPLETED;
    }

    private void requireStatus(TripStatus required, TripStatus target) {
        if (status != required) {
            throw transitionError(target);
        }
    }

    private IllegalStateException transitionError(TripStatus target) {
        return new IllegalStateException("Transition " + status + " -> " + target + " is not allowed");
    }

    public String getId() { return id; }
    public LocalDate getStart() { return start; }
    public LocalDate getEnd() { return end; }
    public TripStatus getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public LocalDate getSubmittedDate() { return submittedDate; }
}
