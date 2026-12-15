package ru.edu.pr03;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class SelfCheck {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        ApprovalRouter router = new ApprovalRouter();
        if (args.length == 1 && args[0].equals("--interactive")) {
            runInteractive(router);
            return;
        }

        Path csvPath = Path.of("data", "sample.csv");
        if (args.length == 2 && args[0].equals("--csv")) {
            csvPath = Path.of(args[1]);
        } else if (args.length != 0) {
            throw new IllegalArgumentException(
                    "Usage: SelfCheck [--interactive | --csv <path>]");
        }

        runUnitChecks(router);
        runDataChecks(router, csvPath);
        System.out.println("TOTAL: " + passed + " PASS, " + failed + " FAIL");
        if (failed > 0) {
            throw new AssertionError("SelfCheck failed: " + failed);
        }
    }

    private static void runUnitChecks(ApprovalRouter router) {
        checkRoute("unit/1 personal + urgent", router,
                10_000, true, RiskLevel.LOW, true, ApprovalRoute.SECURITY_REVIEW);
        checkRoute("unit/2 HIGH + urgent (variant 9)", router,
                10_000, true, RiskLevel.HIGH, false, ApprovalRoute.URGENT_DIRECTOR);
        checkRoute("unit/3 personal + HIGH", router,
                10_000, false, RiskLevel.HIGH, true, ApprovalRoute.SECURITY_REVIEW);
        checkRoute("unit/4 amount + urgent", router,
                600_000, true, RiskLevel.LOW, false, ApprovalRoute.FINANCE_REVIEW);
        checkRoute("unit/5 FAST_TRACK", router,
                10_000, true, RiskLevel.LOW, false, ApprovalRoute.FAST_TRACK);
        checkRoute("unit/6 boundary 500000", router,
                500_000, false, RiskLevel.LOW, false, ApprovalRoute.FINANCE_REVIEW);
        checkRoute("unit/7 STANDARD", router,
                10_000, false, RiskLevel.LOW, false, ApprovalRoute.STANDARD);
        checkRoute("unit/8 MEDIUM", router,
                10_000, false, RiskLevel.MEDIUM, false, ApprovalRoute.STANDARD);
        checkRoute("unit/9 SECURITY_REVIEW", router,
                10_000, false, RiskLevel.LOW, true, ApprovalRoute.SECURITY_REVIEW);
        checkRoute("unit/10 boundary 499999", router,
                499_999, true, RiskLevel.LOW, false, ApprovalRoute.FAST_TRACK);
        checkRoute("unit/11 boundary 500001", router,
                500_001, false, RiskLevel.LOW, false, ApprovalRoute.FINANCE_REVIEW);
        checkError("unit/12 negative amount", router,
                -1, true, RiskLevel.LOW, false, "amount must be >= 0, got -1");
        checkError("unit/13 null risk", router,
                10_000, true, null, false, "risk is null");

        checkRoute("variant/A1 non-urgent HIGH", router,
                10_000, false, RiskLevel.HIGH, false, ApprovalRoute.DIRECTOR_REVIEW);
        checkRoute("variant/A2 large urgent HIGH", router,
                600_000, true, RiskLevel.HIGH, false, ApprovalRoute.URGENT_DIRECTOR);
        checkRoute("variant/A3 personal + urgent + HIGH", router,
                600_000, true, RiskLevel.HIGH, true, ApprovalRoute.SECURITY_REVIEW);

        check("variant/B1 urgent HIGH -> true",
                router.addUrgentDirectorFlag(true, RiskLevel.HIGH));
        check("variant/B2 non-urgent HIGH -> false",
                !router.addUrgentDirectorFlag(false, RiskLevel.HIGH));
        check("variant/B3 urgent MEDIUM -> false",
                !router.addUrgentDirectorFlag(true, RiskLevel.MEDIUM));

    }

    private static void runInteractive(ApprovalRouter router) {
        System.out.println("Введите amount;urgent;risk;personal");
        System.out.println("Для выхода введите exit или пустую строку.");
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                if (line.isEmpty() || line.equals("exit")) {
                    break;
                }
                try {
                    ApprovalRoute route = routeInput(router, line);
                    System.out.println("Маршрут: " + route);
                } catch (IllegalArgumentException e) {
                    System.out.println("Ошибка: " + e.getMessage());
                }
            }
        }
    }

    private static void runDataChecks(ApprovalRouter router, Path csvPath) {
        int lineNumber = 0;
        int caseNumber = 0;
        boolean headerFound = false;

        try {
            for (String line : Files.readAllLines(
                    csvPath, StandardCharsets.UTF_8)) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (!headerFound) {
                    if (!line.equals("amount;urgent;risk;personal;expected")) {
                        throw new IllegalArgumentException("Invalid CSV header");
                    }
                    headerFound = true;
                    continue;
                }

                caseNumber++;
                String name = "data/" + caseNumber + " (line " + lineNumber + ")";
                try {
                    checkDataLine(name, router, line);
                } catch (IllegalArgumentException e) {
                    check(name, false);
                    System.out.println("  invalid test case: " + e.getMessage());
                }
            }
            if (!headerFound || caseNumber == 0) {
                throw new IllegalArgumentException("CSV has no test cases");
            }
        } catch (IOException | IllegalArgumentException e) {
            check("data/file", false);
            System.out.println("  " + e.getMessage());
        }
    }

    private static void checkDataLine(String name, ApprovalRouter router, String line) {
        int separator = line.lastIndexOf(';');
        if (separator < 0) {
            throw new IllegalArgumentException("Missing expected column");
        }
        String input = line.substring(0, separator);
        String expectedText = line.substring(separator + 1);
        boolean expectError = expectedText.equals("ERROR");
        ApprovalRoute expected = expectError ? null : ApprovalRoute.valueOf(expectedText);

        try {
            ApprovalRoute actual = routeInput(router, input);
            check(name, !expectError && actual == expected);
            if (expectError || actual != expected) {
                System.out.println("  expected=" + expectedText + ", actual=" + actual);
            }
        } catch (IllegalArgumentException e) {
            check(name, expectError);
            if (!expectError) {
                System.out.println("  unexpected: " + e.getMessage());
            }
        }
    }

    private static ApprovalRoute routeInput(ApprovalRouter router, String input) {
        String[] fields = input.split(";", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Expected 4 input fields");
        }
        for (String field : fields) {
            if (!field.equals(field.trim())) {
                throw new IllegalArgumentException("Surrounding spaces are forbidden");
            }
        }

        long amount = Long.parseLong(fields[0]);
        boolean urgent = parseBooleanStrict(fields[1]);
        RiskLevel risk = fields[2].equals("null") ? null : RiskLevel.valueOf(fields[2]);
        boolean personal = parseBooleanStrict(fields[3]);
        return router.route(amount, urgent, risk, personal);
    }

    private static boolean parseBooleanStrict(String value) {
        if (value.equals("true")) {
            return true;
        }
        if (value.equals("false")) {
            return false;
        }
        throw new IllegalArgumentException("Expected true or false, got: " + value);
    }

    private static void checkRoute(String name, ApprovalRouter router,
                                   long amount, boolean urgent, RiskLevel risk,
                                   boolean personal, ApprovalRoute expected) {
        try {
            ApprovalRoute actual = router.route(amount, urgent, risk, personal);
            check(name, actual == expected);
            if (actual != expected) {
                System.out.println("  expected=" + expected + ", actual=" + actual);
            }
        } catch (RuntimeException e) {
            check(name, false);
            System.out.println("  unexpected: " + e);
        }
    }

    private static void checkError(String name, ApprovalRouter router,
                                   long amount, boolean urgent, RiskLevel risk,
                                   boolean personal, String expectedMessage) {
        try {
            router.route(amount, urgent, risk, personal);
            check(name, false);
            System.out.println("  expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            check(name, expectedMessage.equals(e.getMessage()));
            if (!expectedMessage.equals(e.getMessage())) {
                System.out.println("  actual message: " + e.getMessage());
            }
        } catch (RuntimeException e) {
            check(name, false);
            System.out.println("  unexpected: " + e);
        }
    }

    private static void check(String name, boolean success) {
        if (success) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }
}
