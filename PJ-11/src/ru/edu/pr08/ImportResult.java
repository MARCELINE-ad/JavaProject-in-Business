package ru.edu.pr08;

import java.util.ArrayList;
import java.util.List;

public class ImportResult {
    private int accepted;
    private final List<ImportError> errors = new ArrayList<>();

    public void addAccepted() { accepted++; }
    public void addError(ImportError e) {
        if (e == null) { throw new IllegalArgumentException("error is null"); }
        errors.add(e);
    }
    public int accepted() { return accepted; }
    // Одна ImportError соответствует одной отклонённой записи, даже при нескольких причинах.
    public int rejected() { return errors.size(); }
    public List<ImportError> errors() { return List.copyOf(errors); }
}
