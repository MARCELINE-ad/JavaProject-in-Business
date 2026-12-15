package ru.edu.pr07;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Единственная точка входа: тесты, CSV и интерактивная демонстрация. */
public class SelfCheck {
    private static final double EPS = 0.001;
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                unitChecks();
                dataChecks(Path.of("data/sample.csv"));
            } else if (args.length == 1 && args[0].equals("--unit")) {
                unitChecks();
            } else if (args.length == 2 && args[0].equals("--csv")) {
                dataChecks(Path.of(args[1]));
            } else if (args.length == 1 && args[0].equals("--interactive")) {
                interactive();
                return;
            } else if (args.length == 1 && args[0].equals("--help")) {
                usage();
                return;
            } else {
                usage();
                System.exit(2);
            }
            System.out.println("TOTAL PASS=" + passed + " FAIL=" + failed);
            if (failed != 0) { System.exit(1); }
        } catch (IOException | RuntimeException e) {
            System.err.println("FAIL runner: " + e.getMessage());
            System.exit(2);
        }
    }

    private static void usage() {
        System.out.println("SelfCheck [--unit | --csv PATH | --interactive | --help]");
        System.out.println("No args: unit + data/sample.csv. Exit codes: 0 success, 1 failed checks, 2 input/IO error.");
    }

    private static final String[] NAMES = {
        "Pickup supports any request", "Pickup cost is zero", "Standard supports weight 15",
        "Standard rejects EXPRESS type", "Standard rejects weight 25", "Standard 12 km costs 600",
        "Standard 5 km minimum 500", "Express supports weight 5", "Express rejects weight 15",
        "Express 5 km order 4000 costs 1040", "Express 20 km order 10000 costs 2100",
        "Factory STANDARD", "Factory EXPRESS", "Factory PICKUP", "Service STANDARD cost 600",
        "Service rejects unsupported Standard", "Service PICKUP cost zero", "Service EXPRESS cost 1040",
        "variant A Scheduled supports all types and heavy requests", "variant A Scheduled 12 km costs 480",
        "variant B converts Standard to Scheduled", "variant B zero distance costs zero",
        "Standard weight exactly 20", "Standard weight just above 20", "Express weight exactly 10",
        "Express weight just above 10", "Standard minimum boundary at 10 km", "Express boundary at 10 km",
        "Scheduled has no minimum", "Scheduled fractional distance", "Scheduled ignores weight and order",
        "Factory SCHEDULED", "Service SCHEDULED dispatch", "variant B converts overweight Express",
        "variant B preserves original record", "variant B null service", "variant B null request",
        "Factory null type rejected", "Standard null request unsupported", "Express rejects STANDARD type",
        "Pickup supports all request types", "Pickup stays free for heavy request", "DeliveryRequest record equality",
        "DeliveryType contains four values", "variant B delegates to supplied service and copies parameters",
        "Standard fractional tariff", "Express fractional surcharge", "Service repeated calls are independent",
        "Input rejects negative distance", "Input rejects negative weight", "Input rejects negative order",
        "Input rejects nonfinite weight"
    };

    private static DeliveryRequest request(DeliveryType type, double distance, double weight, double amount) {
        return new DeliveryRequest(type, distance, weight, amount);
    }

    private static void unitChecks() {
        for (int n = 1; n <= NAMES.length; n++) {
            try {
                unit(n);
                result(true, "unit/" + n + " " + NAMES[n - 1]);
            } catch (Exception | AssertionError e) {
                result(false, "unit/" + n + " " + NAMES[n - 1] + ": " + e.getMessage());
            }
        }
    }

    private static void unit(int n) {
        DeliveryPolicyFactory factory = new DeliveryPolicyFactory();
        DeliveryService service = new DeliveryService(factory);
        StandardCourierPolicy standard = new StandardCourierPolicy();
        ExpressPolicy express = new ExpressPolicy();
        PickupPolicy pickup = new PickupPolicy();
        ScheduledPolicy scheduled = new ScheduledPolicy();
        DeliveryRequest r = request(DeliveryType.STANDARD, 12, 4.5, 12000);
        switch (n) {
            // 1-11: политики и формулы, обязательная таблица раздела 5.5.
            case 1: equal(true, pickup.supports(r)); break;
            case 2: near(0, pickup.calculateCost(r)); break;
            case 3: equal(true, standard.supports(request(DeliveryType.STANDARD, 12, 15, 1000))); break;
            case 4: equal(false, standard.supports(request(DeliveryType.EXPRESS, 12, 5, 1000))); break;
            case 5: equal(false, standard.supports(request(DeliveryType.STANDARD, 12, 25, 1000))); break;
            case 6: near(600, standard.calculateCost(r)); break;
            case 7: near(500, standard.calculateCost(request(DeliveryType.STANDARD, 5, 1, 500))); break;
            case 8: equal(true, express.supports(request(DeliveryType.EXPRESS, 5, 5, 4000))); break;
            case 9: equal(false, express.supports(request(DeliveryType.EXPRESS, 5, 15, 4000))); break;
            case 10: near(1040, express.calculateCost(request(DeliveryType.EXPRESS, 5, 1.2, 4000))); break;
            case 11: near(2100, express.calculateCost(request(DeliveryType.EXPRESS, 20, 5, 10000))); break;
            // 12-18: выбор реализации фабрикой и полиморфный расчёт сервиса.
            case 12: equal(StandardCourierPolicy.class, factory.get(DeliveryType.STANDARD).getClass()); break;
            case 13: equal(ExpressPolicy.class, factory.get(DeliveryType.EXPRESS).getClass()); break;
            case 14: equal(PickupPolicy.class, factory.get(DeliveryType.PICKUP).getClass()); break;
            case 15: near(600, service.calculate(r)); break;
            case 16: unsupported(service, request(DeliveryType.STANDARD, 12, 25, 1000)); break;
            case 17: near(0, service.calculate(request(DeliveryType.PICKUP, 0, 10, 8000))); break;
            case 18: near(1040, service.calculate(request(DeliveryType.EXPRESS, 5, 1.2, 4000))); break;
            // 19-22: две проверки части А и две проверки части Б варианта 9.
            case 19:
                for (DeliveryType type : DeliveryType.values()) {
                    equal(true, scheduled.supports(request(type, 12, 1000, 1000000)));
                }
                break;
            case 20: near(480, scheduled.calculateCost(request(DeliveryType.SCHEDULED, 12, 100, 12000))); break;
            case 21: near(480, service.addScheduledCost(service, r)); break;
            case 22: near(0, service.addScheduledCost(service, request(DeliveryType.EXPRESS, 0, 50, 5000))); break;
            // Дополнительные границы лимитов и минимальных тарифов.
            case 23: equal(true, standard.supports(request(DeliveryType.STANDARD, 12, 20, 1))); break;
            case 24: equal(false, standard.supports(request(DeliveryType.STANDARD, 12, 20.0001, 1))); break;
            case 25: equal(true, express.supports(request(DeliveryType.EXPRESS, 5, 10, 1))); break;
            case 26: equal(false, express.supports(request(DeliveryType.EXPRESS, 5, 10.0001, 1))); break;
            case 27: near(500, standard.calculateCost(request(DeliveryType.STANDARD, 10, 1, 1))); break;
            case 28: near(1040, express.calculateCost(request(DeliveryType.EXPRESS, 10, 1, 4000))); break;
            case 29: near(0, scheduled.calculateCost(request(DeliveryType.SCHEDULED, 0, 100, 5000))); break;
            case 30: near(100, scheduled.calculateCost(request(DeliveryType.SCHEDULED, 2.5, 1, 0))); break;
            case 31: near(200, scheduled.calculateCost(request(DeliveryType.SCHEDULED, 5, 1000, 999999))); break;
            case 32: equal(ScheduledPolicy.class, factory.get(DeliveryType.SCHEDULED).getClass()); break;
            case 33: near(480, service.calculate(request(DeliveryType.SCHEDULED, 12, 50, 100000))); break;
            case 34: near(200, service.addScheduledCost(service, request(DeliveryType.EXPRESS, 5, 15, 3000))); break;
            case 35:
                service.addScheduledCost(service, r);
                equal(request(DeliveryType.STANDARD, 12, 4.5, 12000), r);
                near(600, service.calculate(r)); break;
            case 36:
                try { service.addScheduledCost(null, r); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { /* неверный аргумент отклонён */ } break;
            case 37:
                try { service.addScheduledCost(service, null); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { /* неверный аргумент отклонён */ } break;
            case 38:
                try { factory.get(null); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { /* неверный тип отклонён */ } break;
            case 39: equal(false, standard.supports(null)); break;
            case 40: equal(false, express.supports(r)); break;
            case 41:
                for (DeliveryType type : DeliveryType.values()) {
                    equal(true, pickup.supports(request(type, 50, 100, 99999)));
                }
                break;
            case 42: near(0, pickup.calculateCost(request(DeliveryType.PICKUP, 50, 100, 99999))); break;
            case 43:
                equal(r, request(DeliveryType.STANDARD, 12, 4.5, 12000));
                equal(r.hashCode(), request(DeliveryType.STANDARD, 12, 4.5, 12000).hashCode()); break;
            case 44: equal(4, DeliveryType.values().length); break;
            case 45:
                ObservingFactory observer = new ObservingFactory();
                DeliveryService anotherService = new DeliveryService(observer);
                near(777.25, service.addScheduledCost(anotherService, r));
                equal(DeliveryType.SCHEDULED, observer.selectedType);
                equal(request(DeliveryType.SCHEDULED, 12, 4.5, 12000), observer.policy.received);
                equal(1, observer.policy.supportCalls); equal(1, observer.policy.costCalls); break;
            case 46: near(617.25, standard.calculateCost(request(DeliveryType.STANDARD, 12.345, 1, 0))); break;
            case 47: near(1262.3456, express.calculateCost(request(DeliveryType.EXPRESS, 12.5, 1, 1234.56))); break;
            case 48:
                near(600, service.calculate(r));
                near(0, service.calculate(request(DeliveryType.PICKUP, 0, 1, 0)));
                near(600, service.calculate(r)); break;
            case 49: invalidInput(DeliveryType.STANDARD, -1, 1, 0); break;
            case 50: invalidInput(DeliveryType.EXPRESS, 5, -1, 0); break;
            case 51: invalidInput(DeliveryType.SCHEDULED, 5, 1, -1); break;
            case 52: invalidInput(DeliveryType.SCHEDULED, 5, Double.NaN, 0); break;
            default: throw new AssertionError("unknown unit " + n);
        }
    }

    private static void unsupported(DeliveryService service, DeliveryRequest request) {
        try { service.calculate(request); throw new AssertionError("expected IllegalArgumentException"); }
        catch (IllegalArgumentException expected) { equal("Unsupported delivery", expected.getMessage()); }
    }

    private static void invalidInput(DeliveryType type, double distance, double weight, double order) {
        try { validateInput(type, distance, weight, order); throw new AssertionError("expected IllegalArgumentException"); }
        catch (IllegalArgumentException expected) { /* проверена граница ввода */ }
    }

    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("expected=" + expected + ", actual=" + actual);
        }
    }

    private static void near(double expected, double actual) {
        if (!Double.isFinite(expected) || !Double.isFinite(actual) || Math.abs(actual - expected) >= EPS) {
            throw new AssertionError("expected=" + expected + ", actual=" + actual);
        }
    }

    private static void result(boolean ok, String label) {
        if (ok) { passed++; } else { failed++; }
        System.out.println((ok ? "PASS " : "FAIL ") + label);
    }

    /** Валидация находится на границе ввода: исходный record по методичке не меняется. */
    private static void validateInput(DeliveryType type, double distance, double weight, double order) {
        if (type == null) { throw new IllegalArgumentException("delivery type is null"); }
        if (!Double.isFinite(distance) || !Double.isFinite(weight) || !Double.isFinite(order)) {
            throw new IllegalArgumentException("numbers must be finite");
        }
        if (distance < 0 || weight < 0 || order < 0) {
            throw new IllegalArgumentException("distance, weight and order must be >= 0");
        }
    }

    private static DeliveryRequest parseRequest(String[] values, int offset) {
        DeliveryType type;
        try { type = DeliveryType.valueOf(values[offset]); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("unknown delivery type: " + values[offset]); }
        double distance = Double.parseDouble(values[offset + 1]);
        double weight = Double.parseDouble(values[offset + 2]);
        double order = Double.parseDouble(values[offset + 3]);
        validateInput(type, distance, weight, order);
        return request(type, distance, weight, order);
    }

    private static void dataChecks(Path path) throws IOException {
        DeliveryService service = new DeliveryService(new DeliveryPolicyFactory());
        boolean header = false; int number = 0; int physicalLine = 0;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                physicalLine++;
                if (physicalLine == 1 && line.startsWith("\uFEFF")) { line = line.substring(1); }
                if (line.isEmpty() || line.startsWith("#")) { continue; }
                if (!header) {
                    if (!line.equals("type;distanceKm;weightKg;orderAmount;expected")) {
                        throw new IllegalArgumentException("invalid CSV header");
                    }
                    header = true; continue;
                }
                number++;
                String label = "data/" + number + " line=" + physicalLine;
                try {
                    String[] cells = line.split(";", -1);
                    if (cells.length != 5) { throw new IllegalArgumentException("expected 5 columns"); }
                    for (String cell : cells) {
                        if (!cell.equals(cell.strip())) { throw new IllegalArgumentException("surrounding whitespace forbidden"); }
                    }
                    // Ошибки формата и входных чисел всегда FAIL, а не ложный успешный SKIP.
                    DeliveryRequest r = parseRequest(cells, 0);
                    String expected = cells[4];
                    boolean expectedCost = expected.startsWith("OK:cost=");
                    double expectedNumber = 0;
                    if (expectedCost) {
                        expectedNumber = Double.parseDouble(expected.substring(8));
                        if (!Double.isFinite(expectedNumber) || expectedNumber < 0) {
                            throw new IllegalArgumentException("invalid expected cost");
                        }
                    } else if (!expected.startsWith("SKIP:") || expected.length() == 5) {
                        throw new IllegalArgumentException("expected OK:cost=N or SKIP:reason");
                    }
                    double cost;
                    try { cost = service.calculate(r); }
                    catch (IllegalArgumentException e) {
                        // В текущих политиках фабрика выбирает совпадающий тип;
                        // единственная причина supports=false для валидного ввода — лимит веса.
                        String reason = "Unsupported delivery".equals(e.getMessage()) ? "weight exceeds limit" : e.getMessage();
                        boolean ok = !expectedCost && reason != null && reason.contains(expected.substring(5));
                        result(ok, label + " " + r.type() + " expected=" + expected + " actual=SKIP:" + reason);
                        continue;
                    }
                    boolean ok = expectedCost && Double.isFinite(cost) && Math.abs(cost - expectedNumber) < EPS;
                    result(ok, label + " " + r.type() + " expected=" + expected + " actual=OK:cost=" + cost);
                } catch (Exception | AssertionError e) {
                    result(false, label + ": " + e.getMessage());
                }
            }
        }
        if (!header || number == 0) { throw new IllegalArgumentException("CSV requires header and cases"); }
    }

    private static void interactive() throws IOException {
        DeliveryService service = new DeliveryService(new DeliveryPolicyFactory());
        System.out.println("Delivery calculator | practice 10 | variant 9");
        System.out.println("TYPE distanceKm weightKg orderAmount");
        System.out.println("Types: STANDARD EXPRESS PICKUP SCHEDULED. Decimal point: .");
        System.out.println("Variant B: scheduled TYPE distanceKm weightKg orderAmount");
        System.out.println("exit or empty line to finish");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.strip();
                if (line.isEmpty() || line.equalsIgnoreCase("exit")) { break; }
                try {
                    String[] values = line.split("\\s+");
                    boolean scheduledQuery = values[0].equals("scheduled");
                    int offset = scheduledQuery ? 1 : 0;
                    if (values.length != 4 + offset) { throw new IllegalArgumentException("enter TYPE distance weight order"); }
                    DeliveryRequest r = parseRequest(values, offset);
                    double cost = scheduledQuery ? service.addScheduledCost(service, r) : service.calculate(r);
                    if (!Double.isFinite(cost)) { throw new IllegalArgumentException("calculated cost exceeds numeric range"); }
                    System.out.println("type=" + (scheduledQuery ? DeliveryType.SCHEDULED : r.type()) + " cost=" + cost);
                } catch (RuntimeException e) {
                    System.out.println("ERROR " + e.getClass().getSimpleName() + ": " + e.getMessage());
                }
            }
        }
        System.out.println("Interactive session ended.");
    }

    // Тестовая реализация доказывает, что addScheduledCost вызывает переданный сервис,
    // а не повторяет формулу distance*40 и не использует ошибочно this.calculate.
    private static final class ObservingFactory extends DeliveryPolicyFactory {
        private DeliveryType selectedType;
        private final ObservingPolicy policy = new ObservingPolicy();
        @Override public DeliveryPolicy get(DeliveryType type) { selectedType = type; return policy; }
    }

    private static final class ObservingPolicy implements DeliveryPolicy {
        private DeliveryRequest received;
        private int supportCalls;
        private int costCalls;
        @Override public boolean supports(DeliveryRequest r) { received = r; supportCalls++; return true; }
        @Override public double calculateCost(DeliveryRequest r) { received = r; costCalls++; return 777.25; }
    }
}
