package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class BookingService {
    public static final Duration MIN_DURATION = Duration.ofMinutes(15);
    public static final Duration MAX_DURATION = Duration.ofHours(8);
    public static final Duration BUFFER = Duration.ofMinutes(20); // Вариант 9.
    private final BookingRepository repo;

    public BookingService(BookingRepository repo) {
        if (repo == null) throw new IllegalArgumentException("Repository is required");
        this.repo = repo;
    }

    public Booking book(String id, String room, LocalDateTime start,
                        LocalDateTime end, LocalDateTime now) {
        requireText(id, "Booking id");
        requireText(room, "Room");
        validateInterval(start, end);
        if (now == null) throw new IllegalArgumentException("Current time is required");

        Duration duration = Duration.between(start, end);
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException(
                    "R2: duration must be between 15 minutes and 8 hours");
        }
        if (start.isBefore(now)) {
            throw new IllegalArgumentException("R5: start must not be in the past");
        }
        if (!isAvailable(room, start, end)) {
            throw new IllegalArgumentException("R3: room is not available");
        }
        Booking booking = new Booking(id, room, start, end);
        repo.save(booking); // Изменяем репозиторий только после всех проверок.
        return booking;
    }

    public boolean isAvailable(String room, LocalDateTime start, LocalDateTime end) {
        requireText(room, "Room");
        validateInterval(start, end);
        for (Booking existing : repo.findByRoom(room)) {
            if (overlaps(existing, start, end)) return false;
            // Сравниваем величину разрыва, не прибавляя буфер к крайним датам.
            Duration gap = !end.isAfter(existing.start())
                    ? Duration.between(end, existing.start())
                    : Duration.between(existing.end(), start);
            if (gap.compareTo(BUFFER) < 0) return false;
        }
        return true;
    }

    boolean overlaps(Booking b, LocalDateTime start, LocalDateTime end) {
        return start.isBefore(b.end()) && b.start().isBefore(end);
    }

    // Учитывается полная длительность броней, НАЧИНАЮЩИХСЯ в date.
    // Пересекающиеся исходные записи суммируются; результат ограничен 1.0.
    public double addUtilization(String room, LocalDate date) {
        requireText(room, "Room");
        if (date == null) throw new IllegalArgumentException("Date is required");
        double seconds = 0.0;
        for (Booking b : repo.findByRoom(room)) {
            if (b.start().toLocalDate().equals(date)) {
                Duration d = b.duration();
                seconds += d.getSeconds() + d.getNano() / 1_000_000_000.0;
            }
        }
        return Math.max(0.0, Math.min(1.0, seconds / 86_400.0));
    }

    private static void validateInterval(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("R1: end must be after start");
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
