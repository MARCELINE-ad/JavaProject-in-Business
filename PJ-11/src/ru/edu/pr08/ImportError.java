package ru.edu.pr08;

public record ImportError(int lineNumber, String message) {
    @Override
    public String toString() {
        return "строка " + lineNumber + ": " + message;
    }
}
