package ru.edu.pr08;

public class ClientCsvParser {
    public ClientDraft parse(String line, int lineNumber) {
        if (line == null) {
            throw error(lineNumber, "строка равна null");
        }
        if (line.isEmpty() || line.startsWith("#")) {
            return null;
        }
        // -1 сохраняет пустой адрес в конце строки для последующей валидации.
        String[] fields = line.split(";", -1);
        if (fields.length != 4) {
            throw error(lineNumber, "ожидается 4 поля: inn;name;email;address");
        }
        for (String field : fields) {
            if (!field.equals(field.strip())) {
                throw error(lineNumber, "пробелы по краям полей запрещены");
            }
        }
        return new ClientDraft(fields[0], fields[1], fields[2], fields[3]);
    }

    private IllegalArgumentException error(int lineNumber, String message) {
        return new IllegalArgumentException("строка " + lineNumber + ": " + message);
    }
}
