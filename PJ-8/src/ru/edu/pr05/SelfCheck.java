package ru.edu.pr05;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

/** Единственная точка входа: unit, CSV и интерактивная демонстрация. Без библиотек. */
public class SelfCheck {
    private static final LocalDate DAY = LocalDate.of(2026, 10, 1);
    private static final LocalDate START = LocalDate.of(2026, 10, 10);
    private static final LocalDate END = LocalDate.of(2026, 10, 12);
    private static final String REASON = "0123456789";
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                unitChecks();
                dataChecks(Path.of("data", "sample.csv"));
            } else if (args.length == 1 && args[0].equals("--unit")) {
                unitChecks();
            } else if (args.length == 2 && args[0].equals("--csv")) {
                dataChecks(Path.of(args[1]));
            } else if (args.length == 1 && args[0].equals("--interactive")) {
                interactive(null);
                return;
            } else if (args.length == 3 && args[0].equals("--interactive") && args[1].equals("--date")) {
                interactive(LocalDate.parse(args[2]));
                return;
            } else if (args.length == 1 && args[0].equals("--help")) {
                usage();
                return;
            } else {
                usage();
                System.exit(2);
            }
            System.out.println("TOTAL PASS=" + passed + " FAIL=" + failed);
            if (failed != 0) {
                System.exit(1);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("FAIL runner: " + e.getMessage());
            System.exit(2);
        }
    }

    private static void usage() {
        System.out.println("SelfCheck [--unit | --csv PATH | --interactive [--date yyyy-MM-dd] | --help]");
        System.out.println("No arguments: unit + data/sample.csv. Exit codes: 0 success, 1 failed checks, 2 input/IO error.");
    }

    private static final String[] NAMES = {
        "constructor valid -> DRAFT", "constructor null id", "constructor empty id",
        "constructor null start", "constructor start > end", "submit from DRAFT",
        "submit twice", "approve from SUBMITTED on next day", "approve from DRAFT",
        "reject reason length 10", "reject reason length 3", "reject from DRAFT",
        "cancel from DRAFT", "cancel from COMPLETED", "complete on end date",
        "complete from SUBMITTED", "complete before end", "getRejectionReason retains exact value",
        "variant A same-day approve blocked", "variant A next-day approve allowed",
        "variant B date absent before submit", "variant B date recorded on submit",
        "constructor blank id", "constructor null end", "constructor equal dates",
        "reject null reason", "reject length 9", "reject blank reason",
        "cancel from SUBMITTED", "cancel from APPROVED", "complete null today",
        "variant A multiple days allowed", "variant A clock rollback blocked",
        "variant B failed submit preserves date", "variant B date retained after approve",
        "service create and filter", "service result list is immutable",
        "service invalid create is not stored", "service null trip", "service null status",
        "constructor null clock", "service null clock", "variant B date retained after reject",
        "variant B date retained after cancel", "complete after end"
    };

    private static void unitChecks() {
        for (int n = 1; n <= NAMES.length; n++) {
            try {
                unit(n);
                result(true, "unit/" + n + " " + NAMES[n - 1]);
            } catch (Exception | AssertionError e) {
                result(false, "unit/" + n + " " + NAMES[n - 1] + ": " + e);
            }
        }
        // Полная матрица: 6 состояний x 5 действий, включая терминальные состояния.
        for (TripStatus state : TripStatus.values()) {
            String[] actions = {"SUBMIT", "APPROVE", "REJECT", "CANCEL", "COMPLETE"};
            for (String action : actions) {
                try {
                    matrixCheck(state, action);
                    result(true, "matrix/" + state + "/" + action);
                } catch (Exception | AssertionError e) {
                    result(false, "matrix/" + state + "/" + action + ": " + e);
                }
            }
        }
    }

    private static void unit(int n) {
        MutableClock clock = new MutableClock(DAY, ZoneOffset.UTC);
        BusinessTrip trip;
        BusinessTripService service = new BusinessTripService(clock);
        switch (n) {
            // 1-5. Конструктор: корректные данные и нарушения R1/R2.
            case 1:
                trip = fresh(clock);
                equal(TripStatus.DRAFT, trip.getStatus());
                equal("T", trip.getId()); equal(START, trip.getStart()); equal(END, trip.getEnd());
                equal(null, trip.getRejectionReason()); break;
            case 2: invalidConstructor(null, START, END); break;
            case 3: invalidConstructor("", START, END); break;
            case 4: invalidConstructor("T", null, END); break;
            case 5: invalidConstructor("T", END, START); break;
            // 6-9. submit и approve, базовое ожидание 8 адаптировано к варианту 9.
            case 6:
                trip = fresh(clock); trip.submit(); equal(TripStatus.SUBMITTED, trip.getStatus()); break;
            case 7: expectFailure(IllegalStateException.class, fixture(TripStatus.SUBMITTED, clock), "SUBMIT"); break;
            case 8:
                trip = fresh(clock); trip.submit(); clock.advance(1); trip.approve();
                equal(TripStatus.APPROVED, trip.getStatus()); break;
            case 9: expectFailure(IllegalStateException.class, fresh(clock), "APPROVE"); break;
            // 10-12. reject: граница 10, короткая причина, неверное состояние.
            case 10:
                trip = fixture(TripStatus.SUBMITTED, clock); trip.reject(REASON);
                equal(TripStatus.REJECTED, trip.getStatus()); equal(REASON, trip.getRejectionReason()); break;
            case 11: expectFailure(IllegalArgumentException.class, fixture(TripStatus.SUBMITTED, clock), "REJECT:abc"); break;
            case 12: expectFailure(IllegalStateException.class, fresh(clock), "REJECT"); break;
            // 13-17. cancel и complete: состояния, включённая граница end, ранняя дата.
            case 13:
                trip = fresh(clock); trip.cancel(); equal(TripStatus.CANCELLED, trip.getStatus()); break;
            case 14: expectFailure(IllegalStateException.class, fixture(TripStatus.COMPLETED, clock), "CANCEL"); break;
            case 15:
                trip = fixture(TripStatus.APPROVED, clock); trip.complete(END);
                equal(TripStatus.COMPLETED, trip.getStatus()); break;
            case 16: expectFailure(IllegalStateException.class, fixture(TripStatus.SUBMITTED, clock), "COMPLETE"); break;
            case 17: expectFailure(IllegalStateException.class, fixture(TripStatus.APPROVED, clock), "COMPLETE:2026-10-11"); break;
            // 18. Геттер причины сохраняет исходную строку, включая окружающие пробелы.
            case 18:
                trip = fixture(TripStatus.SUBMITTED, clock); trip.reject("  Travel budget exceeded  ");
                equal("  Travel budget exceeded  ", trip.getRejectionReason()); break;
            // 19-22. Две обязательные проверки части А и две части Б.
            case 19:
                trip = fresh(clock); trip.submit(); expectFailure(IllegalStateException.class, trip, "APPROVE"); break;
            case 20:
                trip = fresh(clock); trip.submit(); clock.advance(1); trip.approve();
                equal(TripStatus.APPROVED, trip.getStatus()); break;
            case 21: equal(null, service.addSubmittedDate(fresh(clock))); break;
            case 22:
                trip = fresh(clock); trip.submit(); equal(DAY, service.addSubmittedDate(trip)); break;
            case 23: invalidConstructor(" \t ", START, END); break;
            case 24: invalidConstructor("T", START, null); break;
            case 25: equal(START, new BusinessTrip("T", START, START).getEnd()); break;
            case 26: expectFailure(IllegalArgumentException.class, fixture(TripStatus.SUBMITTED, clock), "REJECT_NULL"); break;
            case 27: expectFailure(IllegalArgumentException.class, fixture(TripStatus.SUBMITTED, clock), "REJECT:123456789"); break;
            case 28: expectFailure(IllegalArgumentException.class, fixture(TripStatus.SUBMITTED, clock), "REJECT:          "); break;
            case 29:
                trip = fixture(TripStatus.SUBMITTED, clock); trip.cancel(); equal(TripStatus.CANCELLED, trip.getStatus()); break;
            case 30:
                trip = fixture(TripStatus.APPROVED, clock); trip.cancel(); equal(TripStatus.CANCELLED, trip.getStatus()); break;
            case 31: expectFailure(IllegalArgumentException.class, fixture(TripStatus.APPROVED, clock), "COMPLETE_NULL"); break;
            case 32:
                trip = fresh(clock); trip.submit(); clock.advance(5); trip.approve(); equal(TripStatus.APPROVED, trip.getStatus()); break;
            case 33:
                trip = fresh(clock); trip.submit(); clock.setDate(DAY.minusDays(1));
                expectFailure(IllegalStateException.class, trip, "APPROVE"); break;
            case 34:
                trip = fresh(clock); trip.submit(); clock.advance(5);
                expectFailure(IllegalStateException.class, trip, "SUBMIT"); equal(DAY, trip.getSubmittedDate()); break;
            case 35:
                trip = fixture(TripStatus.APPROVED, clock); equal(DAY, service.addSubmittedDate(trip)); break;
            case 36:
                trip = service.create("A", START, END); BusinessTrip other = service.create("B", START, END);
                trip.submit(); equal(List.of(trip), service.findByStatus(TripStatus.SUBMITTED));
                equal(List.of(other), service.findByStatus(TripStatus.DRAFT));
                equal(List.of(), service.findByStatus(TripStatus.REJECTED)); break;
            case 37:
                trip = service.create("A", START, END);
                List<BusinessTrip> found = service.findByStatus(TripStatus.DRAFT);
                try { found.clear(); throw new AssertionError("mutable result"); }
                catch (UnsupportedOperationException expected) { equal(1, service.findByStatus(TripStatus.DRAFT).size()); }
                break;
            case 38:
                try { service.create("", START, END); throw new AssertionError("missing IAE"); }
                catch (IllegalArgumentException expected) { equal(0, service.findByStatus(TripStatus.DRAFT).size()); }
                break;
            case 39:
                try { service.addSubmittedDate(null); throw new AssertionError("missing IAE"); }
                catch (IllegalArgumentException expected) { /* ожидаемое исключение */ } break;
            case 40:
                try { service.findByStatus(null); throw new AssertionError("missing IAE"); }
                catch (IllegalArgumentException expected) { /* ожидаемое исключение */ } break;
            case 41:
                try { new BusinessTrip("T", START, END, null); throw new AssertionError("missing IAE"); }
                catch (IllegalArgumentException expected) { /* ожидаемое исключение */ } break;
            case 42:
                try { new BusinessTripService(null); throw new AssertionError("missing IAE"); }
                catch (IllegalArgumentException expected) { /* ожидаемое исключение */ } break;
            case 43: equal(DAY, service.addSubmittedDate(fixture(TripStatus.REJECTED, clock))); break;
            case 44:
                trip = fixture(TripStatus.SUBMITTED, clock); trip.cancel(); equal(DAY, service.addSubmittedDate(trip)); break;
            case 45:
                trip = fixture(TripStatus.APPROVED, clock); trip.complete(END.plusDays(1));
                equal(TripStatus.COMPLETED, trip.getStatus()); break;
            default: throw new AssertionError("unknown test " + n);
        }
    }

    private static BusinessTrip fresh(Clock clock) {
        return new BusinessTrip("T", START, END, clock);
    }

    private static BusinessTrip fixture(TripStatus state, MutableClock clock) {
        BusinessTrip trip = fresh(clock);
        if (state == TripStatus.DRAFT) { return trip; }
        if (state == TripStatus.CANCELLED) { trip.cancel(); return trip; }
        trip.submit();
        if (state == TripStatus.REJECTED) { trip.reject(REASON); return trip; }
        clock.advance(1);
        if (state == TripStatus.SUBMITTED) { return trip; }
        trip.approve();
        if (state == TripStatus.COMPLETED) { trip.complete(END); }
        return trip;
    }

    private static void matrixCheck(TripStatus state, String action) {
        MutableClock clock = new MutableClock(DAY, ZoneOffset.UTC);
        BusinessTrip trip = fixture(state, clock);
        boolean allowed = (action.equals("SUBMIT") && state == TripStatus.DRAFT)
                || ((action.equals("APPROVE") || action.equals("REJECT")) && state == TripStatus.SUBMITTED)
                || (action.equals("CANCEL") && (state == TripStatus.DRAFT || state == TripStatus.SUBMITTED || state == TripStatus.APPROVED))
                || (action.equals("COMPLETE") && state == TripStatus.APPROVED);
        if (!allowed) {
            expectFailure(IllegalStateException.class, trip, action);
            return;
        }
        act(trip, action.equals("COMPLETE") ? "COMPLETE:2026-10-12" : action, clock);
        TripStatus target;
        switch (action) {
            case "SUBMIT": target = TripStatus.SUBMITTED; break;
            case "APPROVE": target = TripStatus.APPROVED; break;
            case "REJECT": target = TripStatus.REJECTED; break;
            case "CANCEL": target = TripStatus.CANCELLED; break;
            case "COMPLETE": target = TripStatus.COMPLETED; break;
            default: throw new AssertionError(action);
        }
        equal(target, trip.getStatus());
    }

    private static void invalidConstructor(String id, LocalDate start, LocalDate end) {
        try {
            new BusinessTrip(id, start, end);
            throw new AssertionError("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) { /* проверен точный ожидаемый тип */ }
    }

    private static void expectFailure(Class<? extends RuntimeException> type, BusinessTrip trip, String action) {
        TripStatus state = trip.getStatus();
        String reason = trip.getRejectionReason();
        LocalDate submitted = trip.getSubmittedDate();
        try {
            act(trip, action, new MutableClock(DAY, ZoneOffset.UTC));
            throw new AssertionError("expected " + type.getSimpleName());
        } catch (RuntimeException e) {
            equal(type, e.getClass());
        }
        equal(state, trip.getStatus());
        equal(reason, trip.getRejectionReason());
        equal(submitted, trip.getSubmittedDate());
    }

    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("expected=" + expected + ", actual=" + actual);
        }
    }

    private static void result(boolean ok, String name) {
        if (ok) { passed++; } else { failed++; }
        System.out.println((ok ? "PASS " : "FAIL ") + name);
    }

    /** CSV имеет строго 5 столбцов; каждая строка создаёт независимую заявку. */
    private static void dataChecks(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            boolean header = false;
            int physicalLine = 0;
            int count = 0;
            while ((line = reader.readLine()) != null) {
                physicalLine++;
                if (physicalLine == 1 && line.startsWith("\uFEFF")) { line = line.substring(1); }
                if (line.isEmpty() || line.startsWith("#")) { continue; }
                if (!header) {
                    if (!line.equals("id;start;end;action;expected")) {
                        throw new IllegalArgumentException("CSV header must be id;start;end;action;expected");
                    }
                    header = true;
                    continue;
                }
                count++;
                String label = "data/" + count + " line=" + physicalLine;
                try {
                    String[] cells = line.split(";", -1);
                    if (cells.length != 5) { throw new IllegalArgumentException("expected 5 columns"); }
                    for (String cell : cells) {
                        if (!cell.equals(cell.strip())) { throw new IllegalArgumentException("surrounding whitespace is forbidden"); }
                    }
                    // Сначала проверяем формат: ошибочная строка не может замаскироваться под ERROR:IAE.
                    LocalDate start = LocalDate.parse(cells[1]);
                    LocalDate end = LocalDate.parse(cells[2]);
                    String[] actions = cells[3].split(">", -1);
                    for (String action : actions) { validateAction(action); }
                    String expected = cells[4];
                    if (!validExpected(expected)) { throw new IllegalArgumentException("invalid expected " + expected); }
                    MutableClock clock = new MutableClock(DAY, ZoneOffset.UTC);
                    BusinessTrip trip = null;
                    RuntimeException failure = null;
                    boolean constructorError = false;
                    try {
                        trip = new BusinessTrip(cells[0], start, end, clock);
                    } catch (IllegalArgumentException e) {
                        failure = e;
                        constructorError = true;
                    }
                    if (!constructorError) {
                        for (String action : actions) {
                            TripStatus before = trip.getStatus();
                            String reason = trip.getRejectionReason();
                            LocalDate submitted = trip.getSubmittedDate();
                            try { act(trip, action, clock); }
                            catch (RuntimeException e) {
                                equal(before, trip.getStatus()); equal(reason, trip.getRejectionReason());
                                equal(submitted, trip.getSubmittedDate()); failure = e; break;
                            }
                        }
                    }
                    String actual;
                    boolean ok;
                    if (expected.startsWith("SKIP:")) {
                        actual = constructorError ? "SKIP:" + failure.getMessage() : "not a constructor error";
                        ok = constructorError && failure.getClass() == IllegalArgumentException.class
                                && failure.getMessage().contains(expected.substring(5));
                    } else if (failure != null) {
                        actual = "ERROR:" + failure.getClass().getSimpleName();
                        String normalized = expected.replace("ERROR:ISE", "ERROR:IllegalStateException")
                                .replace("ERROR:IAE", "ERROR:IllegalArgumentException");
                        ok = normalized.equals(actual);
                    } else {
                        if (expected.startsWith("OK:submittedDate=")) {
                            actual = "OK:submittedDate=" + new BusinessTripService(clock).addSubmittedDate(trip);
                        } else { actual = "OK:status=" + trip.getStatus(); }
                        ok = expected.equals(actual);
                    }
                    result(ok, label + " " + cells[0] + " expected=" + expected + " actual=" + actual);
                } catch (Exception | AssertionError e) {
                    result(false, label + ": " + e.getMessage());
                }
            }
            if (!header || count == 0) { throw new IllegalArgumentException("CSV must contain header and cases"); }
        }
    }

    private static boolean validExpected(String expected) {
        if (expected.equals("ERROR:ISE") || expected.equals("ERROR:IAE")
                || expected.equals("ERROR:IllegalStateException") || expected.equals("ERROR:IllegalArgumentException")) { return true; }
        if (expected.startsWith("SKIP:")) { return expected.length() > 5; }
        if (expected.startsWith("OK:status=")) {
            TripStatus.valueOf(expected.substring("OK:status=".length())); return true;
        }
        if (expected.startsWith("OK:submittedDate=")) {
            String date = expected.substring("OK:submittedDate=".length());
            if (!date.equals("null")) { LocalDate.parse(date); }
            return true;
        }
        return false;
    }

    private static void validateAction(String action) {
        switch (action) {
            case "SUBMIT": case "APPROVE": case "REJECT": case "CANCEL": case "COMPLETE": case "SUBMITTED_DATE": return;
            default:
                if (action.startsWith("REJECT:") && action.length() > 7) { return; }
                if (action.startsWith("COMPLETE:")) { LocalDate.parse(action.substring(9)); return; }
                if (action.startsWith("DAY+")) {
                    int days = Integer.parseInt(action.substring(4));
                    if (days >= 0 && days <= 36500) { return; }
                }
                throw new IllegalArgumentException("unknown action: " + action);
        }
    }

    private static void act(BusinessTrip trip, String action, MutableClock clock) {
        switch (action) {
            case "SUBMIT": trip.submit(); break;
            case "APPROVE": trip.approve(); break;
            case "REJECT": trip.reject(REASON); break;
            case "CANCEL": trip.cancel(); break;
            case "COMPLETE": trip.complete(LocalDate.now(clock)); break;
            case "SUBMITTED_DATE": new BusinessTripService(clock).addSubmittedDate(trip); break;
            // Эти два токена используются только unit-проверками null, не принимаются из CSV/UI.
            case "REJECT_NULL": trip.reject(null); break;
            case "COMPLETE_NULL": trip.complete(null); break;
            default:
                if (action.startsWith("REJECT:")) { trip.reject(action.substring(7)); }
                else if (action.startsWith("COMPLETE:")) { trip.complete(LocalDate.parse(action.substring(9))); }
                else if (action.startsWith("DAY+")) { clock.advance(Integer.parseInt(action.substring(4))); }
                else { throw new IllegalArgumentException("unknown action: " + action); }
        }
    }

    private static void interactive(LocalDate demoDate) throws IOException {
        MutableClock demoClock = demoDate == null ? null : new MutableClock(demoDate, ZoneId.systemDefault());
        Clock clock = demoClock == null ? Clock.systemDefaultZone() : demoClock;
        BusinessTripService service = new BusinessTripService(clock);
        LocalDate today = LocalDate.now(clock);
        BusinessTrip trip = service.create("DEMO", today, today.plusDays(2));
        System.out.println("Interactive BusinessTrip. " + (demoClock == null ? "System clock." : "Demo clock: " + demoDate));
        System.out.println("SUBMIT | APPROVE | REJECT:reason | CANCEL | COMPLETE[:yyyy-MM-dd] | SUBMITTED_DATE | STATUS");
        System.out.println("NEW id yyyy-MM-dd yyyy-MM-dd | exit | empty line. Demo only: DAY+N");
        show(trip, service, clock);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String command;
            while ((command = reader.readLine()) != null && !command.isEmpty() && !command.equalsIgnoreCase("exit")) {
                try {
                    if (command.startsWith("NEW ")) {
                        String[] parts = command.split(" ", -1);
                        if (parts.length != 4) { throw new IllegalArgumentException("NEW id start end"); }
                        // При ошибке старая активная заявка сохраняется.
                        trip = service.create(parts[1], LocalDate.parse(parts[2]), LocalDate.parse(parts[3]));
                    } else if (!command.equals("STATUS")) {
                        validateAction(command);
                        if (command.startsWith("DAY+") && demoClock == null) {
                            throw new IllegalArgumentException("DAY+N requires --interactive --date yyyy-MM-dd");
                        }
                        MutableClock actionClock = demoClock == null
                                ? new MutableClock(LocalDate.now(clock), clock.getZone()) : demoClock;
                        act(trip, command, actionClock);
                    }
                } catch (RuntimeException e) {
                    System.out.println("ERROR " + e.getClass().getSimpleName() + ": " + e.getMessage());
                }
                show(trip, service, clock);
            }
        }
        System.out.println("Interactive session ended.");
    }

    private static void show(BusinessTrip trip, BusinessTripService service, Clock clock) {
        System.out.println("today=" + LocalDate.now(clock) + " id=" + trip.getId() + " status=" + trip.getStatus()
                + " submittedDate=" + service.addSubmittedDate(trip) + " rejectionReason=" + trip.getRejectionReason());
    }

    /** Тестовые часы доступны только раннеру; модель не получает setter даты отправки. */
    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;
        MutableClock(LocalDate date, ZoneId zone) {
            this.zone = zone;
            setDate(date);
        }
        void setDate(LocalDate date) { instant = date.atStartOfDay(zone).toInstant(); }
        void advance(int days) { setDate(LocalDate.now(this).plusDays(days)); }
        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId newZone) { return Clock.fixed(instant, newZone); }
        @Override public Instant instant() { return instant; }
    }
}
