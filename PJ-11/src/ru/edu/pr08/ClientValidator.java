package ru.edu.pr08;

import java.util.ArrayList;
import java.util.List;

public class ClientValidator {
    private static final int MAX_ADDRESS_LENGTH = 200;

    // Возвращаемый тип сохранён из архива. Ошибки дают IAE согласно R3/R4 в PDF.
    public List<String> validate(ClientDraft d) {
        if (d == null) {
            throw new IllegalArgumentException("карточка равна null");
        }
        List<String> errors = new ArrayList<>();
        String inn = d.inn();
        if (inn == null || (inn.length() != 10 && inn.length() != 12)) {
            errors.add("ИНН должен содержать 10 или 12 цифр");
        }
        if (inn != null && !inn.matches("[0-9]+")) {
            errors.add("ИНН должен содержать только цифры");
        }
        if (d.name() == null || d.name().isBlank()) {
            errors.add("name обязателен");
        }
        String email = d.email();
        if (email == null || email.indexOf('@') < 0) {
            errors.add("email должен содержать @");
        } else if (email.indexOf('@') != email.lastIndexOf('@')) {
            errors.add("email должен содержать ровно один @");
        } else if (email.indexOf('@') == 0) {
            errors.add("email: пустая левая часть");
        } else if (email.indexOf('@') == email.length() - 1) {
            errors.add("email: пустая правая часть");
        }
        // Вариант 9А использует новый метод части Б для проверки длины адреса.
        int addressLength = addAddressLength(d.address());
        if (addressLength <= 0 || d.address().isBlank()) {
            errors.add("address обязателен и не должен быть пустым");
        } else if (addressLength > MAX_ADDRESS_LENGTH) {
            errors.add("address должен содержать не более " + MAX_ADDRESS_LENGTH + " символов");
        }
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", errors));
        }
        return List.of();
    }

    /** Вариант 9Б: исходная длина String, для null возвращается -1. */
    public int addAddressLength(String address) {
        if (address == null) {
            return -1;
        }
        return address.length();
    }
}
