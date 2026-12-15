package ru.edu.pr05;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Хранит заявки и выполняет запросы; переходы остаются в BusinessTrip. */
public class BusinessTripService {
    private final List<BusinessTrip> trips = new ArrayList<>();
    private final Clock clock;

    public BusinessTripService() {
        this(Clock.systemDefaultZone());
    }

    public BusinessTripService(Clock clock) {
        if (clock == null) {
            throw new IllegalArgumentException("clock is null");
        }
        this.clock = clock;
    }

    public BusinessTrip create(String id, LocalDate start, LocalDate end) {
        BusinessTrip trip = new BusinessTrip(id, start, end, clock);
        trips.add(trip);
        return trip;
    }

    public List<BusinessTrip> findByStatus(TripStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("status is null");
        }
        List<BusinessTrip> result = new ArrayList<>();
        for (BusinessTrip trip : trips) {
            if (trip.getStatus() == status) {
                result.add(trip);
            }
        }
        return List.copyOf(result);
    }

    /** Вариант 9Б: запрос даты отправки; до submit возвращает null. */
    public LocalDate addSubmittedDate(BusinessTrip trip) {
        if (trip == null) {
            throw new IllegalArgumentException("trip is null");
        }
        return trip.getSubmittedDate();
    }
}
