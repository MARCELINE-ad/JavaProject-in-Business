package ru.edu.pr10;

import java.util.ArrayList;
import java.util.List;

public class BookingRepository {
    private final List<Booking> data = new ArrayList<>();

    public void save(Booking booking) {
        data.add(booking);
    }

    public List<Booking> findByRoom(String room) {
        return data.stream().filter(b -> b.roomId().equals(room)).toList();
    }
}
