package ru.edu.pr06;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Каталог по уникальному коду и журнал успешных приходов/выдач. */
public class Warehouse {
    private final Map<String, StockItem> items = new HashMap<>();
    private final List<StockMovement> movements = new ArrayList<>();

    // TODO 3 выполнен: null и дубликаты не меняют каталог.
    public void addItem(StockItem item) {
        if (item == null) {
            throw new IllegalArgumentException("item is null");
        }
        if (items.containsKey(item.getCode())) {
            throw new IllegalArgumentException("code already exists: " + item.getCode());
        }
        items.put(item.getCode(), item);
    }

    // TODO 4 выполнен + вариант 9А: нулевые операции запрещены явно на уровне склада.
    public void receive(String code, int q) {
        requirePositiveOperation(q);
        StockItem item = findItem(code);
        item.increase(q);
        movements.add(new StockMovement(code, MovementType.RECEIVE, q));
    }

    // TODO 5 выполнен: журнал пополняется только после успешного уменьшения остатка.
    public void issue(String code, int q) {
        requirePositiveOperation(q);
        StockItem item = findItem(code);
        item.decrease(q);
        movements.add(new StockMovement(code, MovementType.ISSUE, q));
    }

    private void requirePositiveOperation(int q) {
        if (q <= 0) {
            throw new IllegalArgumentException("operation quantity must be > 0: " + q);
        }
    }

    private StockItem findItem(String code) {
        StockItem item = items.get(code);
        if (item == null) {
            throw new IllegalArgumentException("code not found: " + code);
        }
        return item;
    }

    // TODO 6 выполнен: отдельный изменяемый ArrayList, а не коллекция склада.
    public List<StockItem> findByCategory(Category c) {
        if (c == null) {
            throw new IllegalArgumentException("category is null");
        }
        List<StockItem> result = new ArrayList<>();
        for (StockItem item : items.values()) {
            if (item.getCategory() == c) {
                result.add(item);
            }
        }
        return result;
    }

    // TODO 7 выполнен: сводка вычисляется по текущим остаткам, без второго хранилища.
    public Map<Category, Integer> totalsByCategory() {
        Map<Category, Integer> result = new HashMap<>();
        for (StockItem item : items.values()) {
            Category category = item.getCategory();
            int previous = result.getOrDefault(category, 0);
            if (item.getQuantity() > Integer.MAX_VALUE - previous) {
                throw new IllegalArgumentException("category total exceeds int range: " + category);
            }
            result.put(category, previous + item.getQuantity());
        }
        return result;
    }

    public int itemsCount() { return items.size(); }
    public int movementsCount() { return movements.size(); }

    /** Вариант 9Б: число движений переданного склада, а не обязательно this. */
    public int addMovementsCount(Warehouse wh) {
        if (wh == null) {
            throw new IllegalArgumentException("warehouse is null");
        }
        return wh.movements.size();
    }
}
