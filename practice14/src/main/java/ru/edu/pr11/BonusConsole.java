package ru.edu.pr11;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Scanner;

public final class BonusConsole {
    private BonusConsole() {}

    public static EmployeePerformance parse(String line) {
        String[] p = line.split(";", -1);
        if (p.length != 4) throw new IllegalArgumentException("Expected salary;kpi;rating;years");
        return new EmployeePerformance(Double.parseDouble(p[0].trim()),
                Double.parseDouble(p[1].trim()), Integer.parseInt(p[2].trim()),
                Integer.parseInt(p[3].trim()));
    }

    public static void importCsv(Path file) throws IOException {
        BonusCalculator calculator = new BonusCalculator();
        int accepted = 0, rejected = 0, lineNumber = 1;
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !header.replace("\uFEFF", "").equals("salary;kpi;rating;years")) {
                throw new IOException("Expected header: salary;kpi;rating;years");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    double result = calculator.calculate(parse(line));
                    accepted++;
                    System.out.printf(Locale.ROOT, "ACCEPT line %d: %.2f RUB%n", lineNumber, result);
                } catch (IllegalArgumentException ex) {
                    rejected++;
                    System.out.println("REJECT line " + lineNumber + ": " + ex.getMessage());
                }
            }
        }
        System.out.println("CSV RESULT: accepted=" + accepted + ", rejected=" + rejected);
    }

    public static void interactive() {
        Scanner input = new Scanner(System.in, StandardCharsets.UTF_8);
        BonusCalculator calculator = new BonusCalculator();
        System.out.println("Практика 14, вариант 9. Максимальная премия: 20 000 руб.");
        System.out.println("Введите salary;kpi;rating;years или csv;путь, либо exit.");
        while (input.hasNextLine()) {
            String line = input.nextLine().trim();
            if (line.equalsIgnoreCase("exit")) return;
            try {
                if (line.startsWith("csv;")) importCsv(Path.of(line.substring(4)));
                else System.out.printf(Locale.ROOT, "Премия: %.2f руб.%n", calculator.calculate(parse(line)));
            } catch (IllegalArgumentException | IOException ex) {
                System.out.println("ERROR: " + ex.getMessage());
            }
        }
    }
}
