package ru.edu.pr08;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ClientImporter {
    public static final String HEADER = "inn;name;email;address";
    private final ClientCsvParser parser = new ClientCsvParser();
    private final ClientValidator validator = new ClientValidator();
    private final ClientRepository repository;

    public ClientImporter(ClientRepository r) {
        if (r == null) { throw new IllegalArgumentException("repository is null"); }
        repository = r;
    }

    /** Исходная сигнатура архива сохранена. IOException не превращается в ошибку строки. */
    public ImportResult importFile(Path path) throws IOException {
        if (path == null) { throw new IllegalArgumentException("path is null"); }
        ImportResult result = new ImportResult();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header != null && header.startsWith("\uFEFF")) { header = header.substring(1); }
            if (!HEADER.equals(header)) {
                throw new IOException("Ожидается заголовок " + HEADER);
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                // Ошибка одной записи перехватывается внутри цикла, затем чтение продолжается.
                try {
                    processLine(line, lineNumber, result);
                } catch (IllegalArgumentException e) {
                    recordError(lineNumber, result, e);
                }
            }
        }
        return result;
    }

    /** Совместимое имя из методички, делегирует исходному importFile. */
    public ImportResult importFromFile(Path path) throws IOException {
        return importFile(path);
    }

    /** Для ручной демонстрации применяется та же обработка, что внутри файлового цикла. */
    public ImportResult importLine(String line, int lineNumber) {
        ImportResult result = new ImportResult();
        try {
            processLine(line, lineNumber, result);
        } catch (IllegalArgumentException e) {
            recordError(lineNumber, result, e);
        }
        return result;
    }

    private void processLine(String line, int lineNumber, ImportResult result) {
        ClientDraft draft = parser.parse(line, lineNumber);
        if (draft == null) { return; }
        validator.validate(draft);
        // Вариант 9 не меняет R8: выбрана базовая политика отклонения дубликата.
        if (repository.findByInn(draft.inn()) != null) {
            throw new IllegalArgumentException("дубликат ИНН: " + draft.inn());
        }
        Client client = new Client(draft.inn(), draft.name(), draft.email(), draft.address());
        repository.save(client);
        result.addAccepted();
    }

    private void recordError(int lineNumber, ImportResult result, IllegalArgumentException e) {
        String message = e.getMessage();
        String prefix = "строка " + lineNumber + ": ";
        if (message != null && message.startsWith(prefix)) {
            message = message.substring(prefix.length());
        }
        result.addError(new ImportError(lineNumber, message));
    }
}
