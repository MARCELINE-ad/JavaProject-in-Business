package ru.edu.pr08;

/** Результат разбора строки до проверки правил предметной области. */
public record ClientDraft(String inn, String name, String email, String address) {}
