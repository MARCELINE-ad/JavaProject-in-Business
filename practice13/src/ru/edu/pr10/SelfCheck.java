package ru.edu.pr10;

import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class SelfCheck {
    private static final LocalDate DATE = LocalDate.of(2026, 10, 1);
    private static final LocalDateTime NOW = DATE.atStartOfDay();
    private static int passed;

    private static LocalDateTime at(int hour, int minute) { return DATE.atTime(hour, minute); }
    private static BookingService fresh() { return new BookingService(new BookingRepository()); }
    private static Booking existing() { return new Booking("OLD", "R1", at(11, 0), at(12, 0)); }
    private static void check(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
        passed++;
        System.out.println("PASS " + passed + " | " + name);
    }
    private static void rejects(String name, Runnable action) {
        try { action.run(); } catch (IllegalArgumentException ex) { check(name, true); return; }
        throw new AssertionError("Expected IllegalArgumentException: " + name);
    }
    private static void baseTests() {
        Booking b = existing();
        check("01 record duration", b.duration().equals(Duration.ofHours(1)));
        check("02 record accessors", b.id().equals("OLD") && b.roomId().equals("R1")
                && b.start().equals(at(11, 0)) && b.end().equals(at(12, 0)));
        check("03 disjoint intervals", !fresh().overlaps(b, at(9, 0), at(10, 0)));
        check("04 partial overlap", fresh().overlaps(b, at(11, 30), at(12, 30)));
        check("05 touching is NOT an overlap", !fresh().overlaps(b, at(12, 0), at(13, 0)));
        check("06 nested interval", fresh().overlaps(b, at(11, 15), at(11, 45)));
        check("07 empty room available", fresh().isAvailable("R1", at(11, 0), at(12, 0)));
        BookingRepository repo = new BookingRepository(); repo.save(b);
        BookingService service = new BookingService(repo);
        check("08 busy room unavailable", !service.isAvailable("R1", at(11, 30), at(12, 30)));
        service.isAvailable("R1", at(15, 0), at(16, 0));
        check("09 availability does not save", repo.findByRoom("R1").size() == 1);
        Booking created = service.book("NEW", "R1", at(13, 0), at(14, 0), NOW);
        check("10 booking saved", repo.findByRoom("R1").contains(created));
        rejects("11 reversed/equal bounds", () -> fresh().book("B", "R1", at(9, 0), at(9, 0), NOW));
        rejects("12 duration 14 minutes", () -> fresh().book("B", "R1", at(9, 0), at(9, 14), NOW));
        rejects("13 duration 9 hours", () -> fresh().book("B", "R1", at(9, 0), at(18, 0), NOW));
        check("14 minimum 15 minutes", fresh().book("B", "R1", at(9, 0), at(9, 15), NOW) != null);
        check("15 maximum 8 hours", fresh().book("B", "R1", at(9, 0), at(17, 0), NOW) != null);
        rejects("16 past start", () -> fresh().book("B", "R1", NOW.minusMinutes(1), at(1, 0), NOW));
        rejects("17 conflict rejected", () -> service.book("B", "R1", at(11, 30), at(12, 30), NOW));
        // R4 remains true for overlaps; variant 9 additionally rejects touching in book.
        rejects("18 touching rejected by 20-minute buffer", () -> service.book("B", "R1", at(12, 0), at(13, 0), NOW));
    }
    private static void variantTests() {
        BookingRepository repo = new BookingRepository(); repo.save(existing());
        BookingService service = new BookingService(repo);
        rejects("A1 gap 19 minutes rejected", () -> service.book("A", "R1", at(12, 19), at(13, 0), NOW));
        check("A2 gap exactly 20 minutes accepted", service.book("A", "R1", at(12, 20), at(13, 0), NOW) != null);
        check("B1 empty utilization is zero", fresh().addUtilization("R1", DATE) == 0.0);
        BookingRepository loadRepo = new BookingRepository();
        loadRepo.save(new Booking("A", "R1", at(9, 0), at(15, 0)));
        check("B2 six hours = 0.25", new BookingService(loadRepo).addUtilization("R1", DATE) == 0.25);
    }
    private static void extraTests() {
        BookingRepository repo = new BookingRepository(); repo.save(existing());
        BookingService s = new BookingService(repo);
        rejects("gap before booking 19m59s", () -> s.book("B", "R1", at(9, 0), at(10, 40).plusSeconds(1), NOW));
        check("gap before booking exactly 20m", s.book("B", "R1", at(9, 0), at(10, 40), NOW) != null);
        check("other room independent", s.book("C", "R2", at(11, 0), at(12, 0), NOW) != null);
        rejects("8 hours plus one second", () -> fresh().book("X", "R1", at(9, 0), at(17, 0).plusSeconds(1), NOW));
        rejects("15 minutes minus one second", () -> fresh().book("X", "R1", at(9, 0), at(9, 15).minusSeconds(1), NOW));
        check("start exactly now allowed", fresh().book("X", "R1", NOW, NOW.plusMinutes(15), NOW) != null);
        int before = repo.findByRoom("R1").size();
        rejects("rejected operation leaves storage unchanged", () -> s.book("X", "R1", at(11, 0), at(12, 0), NOW));
        check("no save on failure", repo.findByRoom("R1").size() == before);
        BookingRepository nightRepo = new BookingRepository();
        BookingService night = new BookingService(nightRepo);
        night.book("N", "R1", at(23, 30), DATE.plusDays(1).atTime(0, 30), NOW);
        check("midnight duration = 1 hour", nightRepo.findByRoom("R1").get(0).duration().equals(Duration.ofHours(1)));
        check("start-date utilization includes full midnight booking", Math.abs(night.addUtilization("R1", DATE) - 1.0/24) < 1e-12);
        check("next date ignores previous starts", night.addUtilization("R1", DATE.plusDays(1)) == 0);
        check("utilization does not modify repository", nightRepo.findByRoom("R1").size() == 1);
        BookingRepository cappedRepo = new BookingRepository();
        for (int i=0; i<4; i++) cappedRepo.save(new Booking("C"+i, "R1", at(0,0), at(8,0)));
        check("overlapping raw data capped to 1", new BookingService(cappedRepo).addUtilization("R1", DATE) == 1.0);
        rejects("null bounds rejected", () -> fresh().book("X", "R1", null, at(9, 0), NOW));
        rejects("blank room rejected", () -> fresh().book("X", " ", at(9, 0), at(10, 0), NOW));
    }
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--interactive")) {
            BookingConsole.interactive(fresh()); return;
        }
        if (args.length > 0 && args[0].equals("--csv")) {
            if (args.length != 3) throw new IllegalArgumentException("--csv <file> <ISO-now>");
            BookingConsole.importCsv(Path.of(args[1]), LocalDateTime.parse(args[2]), fresh()); return;
        }
        baseTests(); variantTests(); extraTests();
        System.out.println("RESULT: " + passed + "/" + passed + " PASS");
    }
}
