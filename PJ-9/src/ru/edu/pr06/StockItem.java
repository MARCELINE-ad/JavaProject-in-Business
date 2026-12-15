package ru.edu.pr06;

/** Карточка оборудования. Идентичность определяется только неизменяемым code. */
public class StockItem {
    private final String code;
    private final String name;
    private final Category category;
    private int quantity;

    public StockItem(String code, String name, Category category, int quantity) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code is null or blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name is null or blank");
        }
        if (category == null) {
            throw new IllegalArgumentException("category is null");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("quantity must be >= 0 (quantity < 0)");
        }
        this.code = code;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
    }

    // TODO 1 выполнен: положительный приход, без переполнения int.
    public void increase(int q) {
        requirePositive(q);
        if (q > Integer.MAX_VALUE - quantity) {
            throw new IllegalArgumentException("quantity exceeds int range");
        }
        quantity += q;
    }

    // TODO 2 выполнен: количество не может стать отрицательным.
    public void decrease(int q) {
        requirePositive(q);
        if (q > quantity) {
            throw new IllegalArgumentException("quantity cannot become negative");
        }
        quantity -= q;
    }

    private void requirePositive(int q) {
        if (q <= 0) {
            throw new IllegalArgumentException("q must be > 0");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) { return true; }
        if (other == null || getClass() != other.getClass()) { return false; }
        StockItem item = (StockItem) other;
        return code.equals(item.code);
    }

    @Override
    public int hashCode() { return code.hashCode(); }

    public String getCode() { return code; }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public int getQuantity() { return quantity; }
}
