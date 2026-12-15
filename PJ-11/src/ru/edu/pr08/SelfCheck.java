package ru.edu.pr08;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Единственная точка входа: проверки, data-driven, реальный и ручной импорт. */
public class SelfCheck {
    private static final String HEADER = ClientImporter.HEADER + "\n";
    private static final String GOOD = "1234567890;Иван;ivan@mail.ru;Москва";
    private static final String GOOD2 = "123456789012;Анна;anna@mail.ru;Тверь";
    private static final String GOOD3 = "9876543210;Пётр;petr@mail.ru;Омск";
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                unitChecks(); dataChecks(Path.of("data/sample.csv"));
            } else if (args.length == 1 && args[0].equals("--unit")) {
                unitChecks();
            } else if (args.length == 2 && args[0].equals("--csv")) {
                dataChecks(Path.of(args[1]));
            } else if (args.length == 2 && args[0].equals("--import")) {
                printImport(new ClientImporter(new ClientRepository()).importFile(Path.of(args[1])));
                return;
            } else if (args.length == 1 && args[0].equals("--interactive")) {
                interactive(); return;
            } else if (args.length == 1 && args[0].equals("--help")) {
                usage(); return;
            } else {
                usage(); System.exit(2);
            }
            System.out.println("TOTAL PASS=" + passed + " FAIL=" + failed);
            if (failed != 0) { System.exit(1); }
        } catch (IOException | RuntimeException e) {
            System.err.println("FAIL runner: " + e.getMessage());
            System.exit(2);
        }
    }

    private static void usage() {
        System.out.println("SelfCheck [--unit | --csv EXPECTATIONS | --import CLIENTS | --interactive | --help]");
        System.out.println("No args: unit + data/sample.csv. Exit: 0 success, 1 failed checks, 2 input/IO error.");
    }

    private static final String[] NAMES = {
        "parser valid row with address", "parser rejects two fields", "parser empty row ignored",
        "validator INN 10 digits", "validator INN 12 digits", "validator INN 11 digits rejected",
        "validator letters in INN rejected", "validator valid email", "validator missing @ rejected",
        "validator empty email left part", "import three valid records", "import two bad records and continue",
        "missing file throws IOException", "header is not a record", "duplicate INN rejected",
        "empty lines ignored", "ImportResult accepted and rejected", "ImportError localized line number",
        "variant A address required", "variant A address 201 rejected", "variant B address length",
        "variant B null returns minus one", "address exactly 200 accepted", "address helper empty length zero",
        "blank address rejected", "parser preserves trailing empty address", "wrong header fails whole file",
        "empty file requires header", "comments preserve physical line numbers", "INN leading zeros preserved",
        "non-ASCII INN digits rejected", "email multiple @ rejected", "email empty right part rejected",
        "blank name rejected", "null draft rejected", "null parser input rejected", "parser extra fields rejected",
        "surrounding field spaces rejected", "result errors list immutable", "duplicate preserves original card",
        "duplicate against existing repository", "importFromFile alias", "parser error includes line number",
        "valid record after multiple failures saved", "one rejected record for multiple validation causes",
        "manual import shares repository", "null file path rejected", "minimal email a@b accepted",
        "address helper length 200", "address helper length 201", "parser comment ignored", "UTF-8 BOM header"
    };

    private static void unitChecks() {
        for (int n = 1; n <= NAMES.length; n++) {
            try {
                unit(n); result(true, "unit/" + n + " " + NAMES[n - 1]);
            } catch (Exception | AssertionError e) {
                result(false, "unit/" + n + " " + NAMES[n - 1] + ": " + e.getMessage());
            }
        }
    }

    private static ClientDraft draft(String inn, String email, String address) {
        return new ClientDraft(inn, "Иван", email, address);
    }

    private static void unit(int n) throws IOException {
        ClientCsvParser parser = new ClientCsvParser();
        ClientValidator validator = new ClientValidator();
        ClientRepository repository = new ClientRepository();
        ImportResult imported;
        switch (n) {
            // 1-10: базовые сценарии парсера и валидатора адаптированы к обязательному address.
            case 1: equal(new ClientDraft("1234567890", "Иван", "ivan@mail.ru", "Москва"), parser.parse(GOOD, 2)); break;
            case 2: parseError("1234567890;Иван", 2, "ожидается 4 поля"); break;
            case 3: equal(null, parser.parse("", 3)); break;
            case 4: equal(List.of(), validator.validate(draft("1234567890", "a@b", "Москва"))); break;
            case 5: equal(List.of(), validator.validate(draft("123456789012", "a@b", "Москва"))); break;
            case 6: validationError(draft("12345678901", "a@b", "Москва"), "10 или 12 цифр"); break;
            case 7: validationError(draft("12345abc90", "a@b", "Москва"), "только цифры"); break;
            case 8: equal(List.of(), validator.validate(draft("1234567890", "ivan@mail.ru", "Москва"))); break;
            case 9: validationError(draft("1234567890", "no_at_sign", "Москва"), "email должен содержать @"); break;
            case 10: validationError(draft("1234567890", "@mail.ru", "Москва"), "пустая левая часть"); break;
            // 11-18: устойчивый файловый импорт, дубликаты и результат.
            case 11:
                imported = importText(HEADER + GOOD + "\n" + GOOD2 + "\n" + GOOD3 + "\n", repository);
                counts(imported, 3, 0); equal("Москва", repository.findByInn("1234567890").address()); break;
            case 12:
                imported = importText(HEADER + "123;Ошибка;a@b;Москва\n12345678901;Ошибка;a@b;Москва\n" + GOOD + "\n", repository);
                counts(imported, 1, 2); equal(2, imported.errors().get(0).lineNumber()); equal(3, imported.errors().get(1).lineNumber()); break;
            case 13:
                Path missing = Files.createTempFile("pr11-missing-", ".csv"); Files.delete(missing);
                try { new ClientImporter(repository).importFile(missing); throw new AssertionError("expected IOException"); }
                catch (IOException expected) { /* ошибка файла не превращена в ImportError */ } break;
            case 14: counts(importText(HEADER + GOOD + "\n" + GOOD2 + "\n", repository), 2, 0); break;
            case 15: counts(importText(HEADER + GOOD + "\n" + GOOD + "\n", repository), 1, 1); break;
            case 16: counts(importText(HEADER + "\n" + GOOD + "\n\n", repository), 1, 0); break;
            case 17:
                imported = new ImportResult();
                for (int i = 0; i < 5; i++) { imported.addAccepted(); }
                imported.addError(new ImportError(2, "ошибка")); imported.addError(new ImportError(3, "ошибка"));
                counts(imported, 5, 2); break;
            case 18: equal("строка 7: причина", new ImportError(7, "причина").toString()); break;
            // 19-22: по две обязательные проверки частей А и Б варианта 9.
            case 19: validationError(draft("1234567890", "a@b", ""), "address обязателен"); break;
            case 20: validationError(draft("1234567890", "a@b", "А".repeat(201)), "не более 200"); break;
            case 21: equal(6, validator.addAddressLength("Москва")); break;
            case 22: equal(-1, validator.addAddressLength(null)); break;
            case 23: equal(List.of(), validator.validate(draft("1234567890", "a@b", "А".repeat(200)))); break;
            case 24: equal(0, validator.addAddressLength("")); break;
            case 25: validationError(draft("1234567890", "a@b", "   "), "address обязателен"); break;
            case 26:
                ClientDraft emptyAddress = parser.parse("1234567890;Иван;a@b;", 4);
                equal("", emptyAddress.address()); validationError(emptyAddress, "address обязателен"); break;
            case 27: fileError("inn;name;email\n" + GOOD + "\n"); break;
            case 28: fileError(""); break;
            case 29:
                imported = importText(HEADER + "# комментарий\n\n123;Ошибка;a@b;Москва\n" + GOOD + "\n", repository);
                counts(imported, 1, 1); equal(4, imported.errors().get(0).lineNumber()); break;
            case 30:
                equal(List.of(), validator.validate(draft("0000000001", "a@b", "Москва")));
                imported = importText(HEADER + "0000000001;Иван;a@b;Москва\n", repository);
                counts(imported, 1, 0); equal("0000000001", repository.findByInn("0000000001").inn()); break;
            case 31: validationError(draft("１２３４５６７８９０", "a@b", "Москва"), "только цифры"); break;
            case 32: validationError(draft("1234567890", "a@@b", "Москва"), "ровно один @"); break;
            case 33: validationError(draft("1234567890", "a@", "Москва"), "пустая правая часть"); break;
            case 34: validationError(new ClientDraft("1234567890", " ", "a@b", "Москва"), "name обязателен"); break;
            case 35: validationError(null, "равна null"); break;
            case 36: parseError(null, 3, "равна null"); break;
            case 37: parseError(GOOD + ";EXTRA", 3, "ожидается 4 поля"); break;
            case 38: parseError("1234567890; Иван;a@b;Москва", 3, "пробелы по краям"); break;
            case 39:
                imported = new ImportResult(); imported.addError(new ImportError(2, "ошибка"));
                try { imported.errors().clear(); throw new AssertionError("mutable errors"); }
                catch (UnsupportedOperationException expected) { equal(1, imported.rejected()); } break;
            case 40:
                imported = importText(HEADER + GOOD + "\n1234567890;Дубль;new@mail.ru;Другой адрес\n", repository);
                counts(imported, 1, 1); equal("Иван", repository.findByInn("1234567890").name());
                equal("Москва", repository.findByInn("1234567890").address()); break;
            case 41:
                repository.save(new Client("1234567890", "Старый", "old@b", "Омск"));
                counts(importText(HEADER + GOOD + "\n", repository), 0, 1);
                equal("Старый", repository.findByInn("1234567890").name()); break;
            case 42: counts(importText(HEADER + GOOD + "\n", repository, true), 1, 0); break;
            case 43: parseError("bad", 17, "строка 17:"); break;
            case 44:
                imported = importText(HEADER + "bad\n123;Ошибка;bad;\n" + GOOD3 + "\n", repository);
                counts(imported, 1, 2); equal("Омск", repository.findByInn("9876543210").address()); break;
            case 45:
                imported = importText(HEADER + "123;Ошибка;bad;\n", repository); counts(imported, 0, 1);
                check(imported.errors().get(0).message().contains("email"), "missing email cause");
                check(imported.errors().get(0).message().contains("address"), "missing address cause"); break;
            case 46:
                ClientImporter importer = new ClientImporter(repository);
                counts(importer.importLine(GOOD, 1), 1, 0); counts(importer.importLine(GOOD, 2), 0, 1); break;
            case 47:
                try { new ClientImporter(repository).importFile(null); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { /* неверный путь */ } break;
            case 48: equal(List.of(), validator.validate(draft("1234567890", "a@b", "Москва"))); break;
            case 49: equal(200, validator.addAddressLength("А".repeat(200))); break;
            case 50: equal(201, validator.addAddressLength("А".repeat(201))); break;
            case 51: equal(null, parser.parse("# комментарий", 3)); break;
            case 52: counts(importText("\uFEFF" + HEADER + GOOD + "\n", repository), 1, 0); break;
            default: throw new AssertionError("unknown unit " + n);
        }
    }

    private static ImportResult importText(String text, ClientRepository repository) throws IOException {
        return importText(text, repository, false);
    }

    private static ImportResult importText(String text, ClientRepository repository, boolean alias) throws IOException {
        Path file = Files.createTempFile("pr11-check-", ".csv");
        try {
            Files.writeString(file, text, StandardCharsets.UTF_8);
            ClientImporter importer = new ClientImporter(repository);
            return alias ? importer.importFromFile(file) : importer.importFile(file);
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void fileError(String text) throws IOException {
        try { importText(text, new ClientRepository()); throw new AssertionError("expected IOException"); }
        catch (IOException expected) { /* ошибка структуры всего файла */ }
    }

    private static void validationError(ClientDraft draft, String message) {
        try { new ClientValidator().validate(draft); throw new AssertionError("expected IAE"); }
        catch (IllegalArgumentException expected) { check(expected.getMessage().contains(message), expected.getMessage()); }
    }

    private static void parseError(String line, int number, String message) {
        try { new ClientCsvParser().parse(line, number); throw new AssertionError("expected IAE"); }
        catch (IllegalArgumentException expected) { check(expected.getMessage().contains(message), expected.getMessage()); }
    }

    private static void counts(ImportResult result, int accepted, int rejected) {
        equal(accepted, result.accepted()); equal(rejected, result.rejected()); equal(rejected, result.errors().size());
    }

    private static void check(boolean ok, String message) { if (!ok) { throw new AssertionError(message); } }
    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) { throw new AssertionError("expected=" + expected + ", actual=" + actual); }
    }
    private static void result(boolean ok, String label) {
        if (ok) { passed++; } else { failed++; }
        System.out.println((ok ? "PASS " : "FAIL ") + label);
    }

    private record ExpectedRow(int lineNumber, String raw, String expected, boolean validMetadata) {}

    /** expected — тестовая метаинформация, её не получает производственный парсер. */
    private static void dataChecks(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty()) { throw new IllegalArgumentException("empty expectations file"); }
        String header = lines.get(0);
        if (header.startsWith("\uFEFF")) { header = header.substring(1); }
        if (!header.equals(ClientImporter.HEADER + ";expected")) {
            throw new IllegalArgumentException("expected header: " + ClientImporter.HEADER + ";expected");
        }
        StringBuilder rawFile = new StringBuilder(HEADER);
        List<ExpectedRow> rows = new ArrayList<>();
        int wantedAccepted = 0;
        int wantedRejected = 0;
        boolean validMetadata = true;
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isEmpty() || line.startsWith("#")) { rawFile.append(line).append('\n'); continue; }
            int lastSeparator = line.lastIndexOf(';');
            String raw = lastSeparator < 0 ? line : line.substring(0, lastSeparator);
            String expected = lastSeparator < 0 ? "" : line.substring(lastSeparator + 1);
            boolean valid = !raw.isEmpty() && expected.equals(expected.strip())
                    && (expected.equals("OK") || (expected.startsWith("SKIP:") && expected.length() > 5));
            rows.add(new ExpectedRow(i + 1, raw, expected, valid));
            rawFile.append(raw).append('\n');
            validMetadata = validMetadata && valid;
            if (expected.equals("OK")) { wantedAccepted++; }
            else if (expected.startsWith("SKIP:") && expected.length() > 5) { wantedRejected++; }
        }
        if (rows.isEmpty()) { throw new IllegalArgumentException("expectations require cases"); }
        ClientRepository repository = new ClientRepository();
        ImportResult imported = importText(rawFile.toString(), repository);
        Map<Integer, ImportError> errors = new HashMap<>();
        for (ImportError error : imported.errors()) { errors.put(error.lineNumber(), error); }
        int n = 0;
        for (ExpectedRow row : rows) {
            n++;
            ImportError error = errors.get(row.lineNumber());
            boolean accepted = error == null;
            boolean ok = row.validMetadata() && (row.expected().equals("OK") ? accepted
                    : !accepted && error.message().contains(row.expected().substring(5)));
            String actual = accepted ? "OK" : "SKIP:" + error.message();
            result(ok, "data/" + n + " line=" + row.lineNumber() + " expected=" + row.expected() + " actual=" + actual);
        }
        boolean summary = validMetadata && imported.accepted() == wantedAccepted && imported.rejected() == wantedRejected;
        result(summary, "data/summary accepted=" + imported.accepted() + " rejected=" + imported.rejected());
    }

    private static void printImport(ImportResult result) {
        System.out.println("accepted=" + result.accepted() + " rejected=" + result.rejected());
        for (ImportError error : result.errors()) { System.out.println(error); }
    }

    private static void interactive() throws IOException {
        ClientRepository repository = new ClientRepository();
        ClientImporter importer = new ClientImporter(repository);
        ClientValidator validator = new ClientValidator();
        int manualLine = 1;
        System.out.println("Client import | practice 11 | variant 9");
        System.out.println("Enter CSV file path (header inn;name;email;address).");
        System.out.println("Manual: line inn;name;email;address | find INN | length ADDRESS | exit");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.equalsIgnoreCase("exit")) { break; }
                try {
                    if (line.startsWith("line ")) {
                        printImport(importer.importLine(line.substring(5), manualLine++));
                    } else if (line.startsWith("find ")) {
                        Client client = repository.findByInn(line.substring(5));
                        System.out.println(client == null ? "not found" : client);
                    } else if (line.startsWith("length ")) {
                        System.out.println("addressLength=" + validator.addAddressLength(line.substring(7)));
                    } else {
                        String filename = line.strip();
                        if (filename.length() >= 2 && filename.startsWith("\"") && filename.endsWith("\"")) {
                            filename = filename.substring(1, filename.length() - 1);
                        }
                        printImport(importer.importFile(Path.of(filename)));
                    }
                } catch (IOException e) {
                    System.out.println("FILE ERROR: " + e.getMessage());
                } catch (RuntimeException e) {
                    System.out.println("ERROR " + e.getClass().getSimpleName() + ": " + e.getMessage());
                }
            }
        }
        System.out.println("Interactive session ended.");
    }
}
