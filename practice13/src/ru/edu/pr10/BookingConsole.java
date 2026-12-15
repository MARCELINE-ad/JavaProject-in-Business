package ru.edu.pr10;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import java.util.UUID;

public final class BookingConsole {
    private BookingConsole() {}

    public static void importCsv(Path file, LocalDateTime now, BookingService service)
            throws IOException {
        int accepted = 0, rejected = 0, number = 1;
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || !header.replace("\uFEFF", "").equals("room;start;end")) {
                throw new IOException("Expected header: room;start;end");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                number++;
                try {
                    String[] fields = line.split(";", -1);
                    if (fields.length != 3) throw new IllegalArgumentException("Expected 3 columns");
                    Booking b = service.book("CSV-" + UUID.randomUUID(), fields[0].trim(),
                            LocalDateTime.parse(fields[1].trim()),
                            LocalDateTime.parse(fields[2].trim()), now);
                    accepted++;
                    System.out.println("ACCEPT line " + number + ": " + b.roomId()
                            + " " + b.start() + " / " + b.end());
                } catch (IllegalArgumentException | DateTimeParseException ex) {
                    rejected++;
                    System.out.println("REJECT line " + number + ": " + ex.getMessage());
                }
            }
        }
        System.out.println("CSV RESULT: accepted=" + accepted + ", rejected=" + rejected);
    }

    public static void interactive(BookingService service) {
        Scanner input = new Scanner(System.in, StandardCharsets.UTF_8);
        System.out.println("Практика 13, вариант 9. Буфер: 20 минут.");
        System.out.println("book;id;room;start;end;now | available;room;start;end");
        System.out.println("load;room;YYYY-MM-DD | csv;path;now | exit");
        while (input.hasNextLine()) {
            String[] p = input.nextLine().split(";", -1);
            try {
                switch (p[0].trim()) {
                    case "book" -> {
                        requireSize(p, 6);
                        System.out.println(service.book(p[1], p[2], LocalDateTime.parse(p[3]),
                                LocalDateTime.parse(p[4]), LocalDateTime.parse(p[5])));
                    }
                    case "available" -> {
                        requireSize(p, 4);
                        System.out.println(service.isAvailable(p[1],
                                LocalDateTime.parse(p[2]), LocalDateTime.parse(p[3])));
                    }
                    case "load" -> {
                        requireSize(p, 3);
                        System.out.printf(java.util.Locale.ROOT, "%.6f%n",
                                service.addUtilization(p[1], LocalDate.parse(p[2])));
                    }
                    case "csv" -> {
                        requireSize(p, 3);
                        importCsv(Path.of(p[1]), LocalDateTime.parse(p[2]), service);
                    }
                    case "exit" -> { return; }
                    default -> System.out.println("Неизвестная команда");
                }
            } catch (IllegalArgumentException | DateTimeParseException | IOException ex) {
                System.out.println("ERROR: " + ex.getMessage());
            }
        }
    }

    private static void requireSize(String[] fields, int expected) {
        if (fields.length != expected) throw new IllegalArgumentException("Wrong number of fields");
    }
}
