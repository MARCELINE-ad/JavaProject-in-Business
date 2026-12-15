package ru.edu.pr04;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class SelfCheck {
    private static int passed;
    private static int failed;
    private static final Employee EMPLOYEE = new Employee("E01", "Другов Артём");
    private static final OrderService SERVICE = new OrderService();

    public static void main(String[] args) {
        if (args.length == 1 && args[0].equals("--interactive")) {
            interactive();
            return;
        }
        Path path = Path.of("data", "sample.csv");
        if (args.length == 2 && args[0].equals("--csv")) {
            path = Path.of(args[1]);
        } else if (args.length != 0) {
            throw new IllegalArgumentException("Usage: SelfCheck [--interactive | --csv <path>]");
        }
        runUnits();
        runData(path);
        System.out.println("TOTAL: " + passed + " PASS, " + failed + " FAIL");
        if (failed != 0) {
            throw new AssertionError("SelfCheck failed: " + failed);
        }
    }

    private static Order order(double price, int quantity) {
        Order order = SERVICE.createOrder(EMPLOYEE);
        order.addProduct(new Product("P1", "Mouse", price), quantity);
        return order;
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new AssertionError("Unexpected result");
        }
    }

    private static void check(String name, boolean success, String detail) {
        if (success) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name + ": " + detail);
        }
    }

    private static void runUnits() {
        String[] names = {
            "unit/1 valid Product", "unit/2 null id", "unit/3 empty id",
            "unit/4 null name", "unit/5 zero price", "unit/6 negative price",
            "unit/7 valid OrderItem", "unit/8 quantity 0", "unit/9 quantity 101",
            "unit/10 quantity 1", "unit/11 quantity 100", "unit/12 increase",
            "unit/13 two products", "unit/14 merge same id", "unit/15 total",
            "unit/16 confirm", "unit/17 confirm empty", "unit/18 add confirmed",
            "variant/A1 round down", "variant/A2 half rounds up",
            "variant/A3 round complete sum", "variant/B1 rounded down long",
            "variant/B2 rounded up long", "variant/B3 empty rounded total",
            "extra/1 remove and recalculate", "extra/2 remove confirmed",
            "extra/3 confirm twice", "extra/4 unmodifiable list",
            "extra/5 detached items", "extra/6 increase overflow",
            "extra/7 delta zero", "extra/8 null product", "extra/9 null employee",
            "extra/10 failed merge is atomic", "extra/11 blank name",
            "extra/12 NaN price", "extra/13 infinite price", "extra/14 snapshot"
        };
        for (int i = 0; i < names.length; i++) {
            try {
                runUnit(i + 1);
                check(names[i], true, "");
            } catch (RuntimeException | AssertionError e) {
                check(names[i], false, e.toString());
            }
        }
    }

    private static void runUnit(int id) {
        switch (id) {
            case 1: {
                Product p = new Product("P1", "Mouse", 1000);
                require(p.getId().equals("P1") && p.getName().equals("Mouse") && p.getPrice() == 1000);
                break;
            }
            case 2: case 3: case 4: case 5: case 6:
            case 8: case 9: case 30: case 31: case 32: case 34: case 35: case 36: case 37:
                expectException(id, IllegalArgumentException.class); break;
            case 17: case 18: case 26: case 27:
                expectException(id, IllegalStateException.class); break;
            case 28: expectException(id, UnsupportedOperationException.class); break;
            case 33: expectException(id, NullPointerException.class); break;
            case 7: {
                OrderItem item = new OrderItem(new Product("P1", "Mouse", 1000), 2);
                require(item.getQuantity() == 2 && item.getLineTotal() == 2000); break;
            }
            case 10: require(order(1000, 1).getItems().get(0).getQuantity() == 1); break;
            case 11: require(order(1000, 100).getItems().get(0).getQuantity() == 100); break;
            case 12: {
                OrderItem item = new OrderItem(new Product("P1", "Mouse", 1000), 2);
                item.increase(3); require(item.getQuantity() == 5); break;
            }
            case 13: {
                Order o = order(1000, 2); o.addProduct(new Product("P2", "Cable", 250), 3);
                require(o.getItems().size() == 2); break;
            }
            case 14: {
                Order o = order(1000, 2); o.addProduct(new Product("P1", "Mouse", 1000), 3);
                require(o.getItems().size() == 1 && o.getItems().get(0).getQuantity() == 5); break;
            }
            case 15: {
                Order o = order(1000, 2); o.addProduct(new Product("P2", "Cable", 250), 3);
                require(o.total() == 2750); break;
            }
            case 16: {
                Order o = order(1000, 1); o.confirm();
                require(o.getStatus() == OrderStatus.CONFIRMED && o.getEmployee().equals(EMPLOYEE)); break;
            }
            case 19: require(order(10.49, 1).total() == 10.0); break;
            case 20: require(order(10.50, 1).total() == 11.0); break;
            case 21: {
                Order o = order(10.49, 1); o.addProduct(new Product("P2", "Cable", 10.49), 1);
                require(o.total() == 21.0); break;
            }
            case 22: require(SERVICE.addRoundedTotal(order(22.49, 1)) == 22L); break;
            case 23: require(SERVICE.addRoundedTotal(order(22.50, 1)) == 23L); break;
            case 24: require(SERVICE.addRoundedTotal(SERVICE.createOrder(EMPLOYEE)) == 0L); break;
            case 25: {
                Order o = order(10.49, 1); o.addProduct(new Product("P2", "Cable", 20.50), 1);
                o.removeProduct("P1"); require(o.getItems().size() == 1 && o.total() == 21); break;
            }
            case 29: {
                Order o = order(1000, 2); o.confirm();
                o.getItems().get(0).increase(1);
                require(o.getItems().get(0).getQuantity() == 2 && o.total() == 2000); break;
            }
            case 38: {
                Order o = order(1000, 2); List<OrderItem> before = o.getItems();
                o.addProduct(new Product("P1", "Mouse", 1000), 3);
                require(before.get(0).getQuantity() == 2 && o.getItems().get(0).getQuantity() == 5); break;
            }
            default: throw new AssertionError("Unknown test " + id);
        }
    }

    private static void expectException(int id, Class<? extends RuntimeException> type) {
        try {
            invalidOperation(id);
        } catch (RuntimeException e) {
            require(type.isInstance(e));
            return;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void invalidOperation(int id) {
        switch (id) {
            case 2: new Product(null, "Mouse", 1000); break;
            case 3: new Product("", "Mouse", 1000); break;
            case 4: new Product("P1", null, 1000); break;
            case 5: new Product("P1", "Mouse", 0); break;
            case 6: new Product("P1", "Mouse", -100); break;
            case 8: order(1000, 0); break;
            case 9: order(1000, 101); break;
            case 17: SERVICE.createOrder(EMPLOYEE).confirm(); break;
            case 18: {
                Order o = order(1000, 1); o.confirm();
                o.addProduct(new Product("P2", "Cable", 100), 1); break;
            }
            case 26: { Order o = order(1000, 1); o.confirm(); o.removeProduct("P1"); break; }
            case 27: { Order o = order(1000, 1); o.confirm(); o.confirm(); break; }
            case 28: {
                order(1000, 1).getItems().add(new OrderItem(new Product("P2", "Cable", 100), 1)); break;
            }
            case 30: {
                OrderItem item = new OrderItem(new Product("P1", "Mouse", 1000), 2);
                try { item.increase(Integer.MAX_VALUE); }
                catch (IllegalArgumentException e) { require(item.getQuantity() == 2); throw e; }
                break;
            }
            case 31: new OrderItem(new Product("P1", "Mouse", 1000), 2).increase(0); break;
            case 32: new OrderItem(null, 1); break;
            case 33: SERVICE.createOrder(null); break;
            case 34: {
                Order o = order(1000, 99);
                try { o.addProduct(new Product("P1", "Mouse", 1000), 2); }
                catch (IllegalArgumentException e) {
                    require(o.getItems().size() == 1 && o.getItems().get(0).getQuantity() == 99); throw e;
                }
                break;
            }
            case 35: new Product("P1", "  ", 1000); break;
            case 36: new Product("P1", "Mouse", Double.NaN); break;
            case 37: new Product("P1", "Mouse", Double.POSITIVE_INFINITY); break;
            default: throw new AssertionError("Unknown invalid operation " + id);
        }
    }

    private static void runData(Path path) {
        Order o = SERVICE.createOrder(EMPLOYEE);
        boolean header = false;
        int number = 0;
        int lineNumber = 0;
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("\uFEFF")) { line = line.substring(1); }
                if (line.isEmpty() || line.startsWith("#")) { continue; }
                if (!header) {
                    if (!line.equals("productId;name;price;quantity;expected")) {
                        throw new IllegalArgumentException("Invalid CSV header");
                    }
                    header = true;
                    continue;
                }
                number++;
                String name = "data/" + number;
                try { dataLine(o, line); check(name, true, ""); }
                catch (RuntimeException | AssertionError e) {
                    check(name, false, "line " + lineNumber + ": " + e.getMessage());
                }
            }
            if (!header || number == 0) { throw new IllegalArgumentException("CSV has no cases"); }
        } catch (IOException | IllegalArgumentException e) {
            check("data/file", false, e.toString());
        }
    }

    private static void dataLine(Order o, String line) {
        String[] fields = line.split(";", -1);
        if (fields[0].equals("TOTAL")) {
            require(fields.length == 3 && fields[1].startsWith("positions=") && fields[2].startsWith("sum="));
            strict(fields);
            int count = Integer.parseInt(fields[1].substring(10));
            double sum = Double.parseDouble(fields[2].substring(4));
            require(Double.isFinite(sum) && sum >= 0 && o.getItems().size() == count && o.total() == sum);
            require(SERVICE.addRoundedTotal(o) == Math.round(sum));
            return;
        }
        if (fields[0].equals("CONFIRM")) {
            require(fields.length == 2);
            String expected = fields[1];
            require(expected.equals("OK") || expected.equals("ERROR:IllegalStateException"));
            try { o.confirm(); require(expected.equals("OK")); }
            catch (IllegalStateException e) { require(expected.equals("ERROR:IllegalStateException")); }
            return;
        }
        int separator = line.lastIndexOf(';');
        require(separator >= 0);
        String expected = line.substring(separator + 1);
        require(expected.matches("OK:(merged,)?qty=[1-9][0-9]*") || expected.equals("merged")
                || (expected.startsWith("SKIP:") && expected.length() > 5)
                || expected.equals("ERROR:IllegalStateException"));
        try {
            String[] productFields = line.substring(0, separator).split(";", -1);
            requireInput(productFields.length == 4, "Expected 4 product fields");
            strict(productFields);
            int oldQuantity = quantity(o, productFields[0]);
            add(o, productFields);
            String actual = "OK:" + (oldQuantity > 0 ? "merged," : "") + "qty=" + quantity(o, productFields[0]);
            require(expected.equals(actual) || (expected.equals("merged") && oldQuantity > 0));
        } catch (IllegalArgumentException e) {
            require(expected.startsWith("SKIP:") && e.getMessage().startsWith(expected.substring(5)));
        } catch (IllegalStateException e) {
            require(expected.equals("ERROR:IllegalStateException"));
        }
    }

    private static int quantity(Order order, String id) {
        for (OrderItem item : order.getItems()) {
            if (item.getProduct().getId().equals(id)) { return item.getQuantity(); }
        }
        return 0;
    }

    private static void requireInput(boolean valid, String message) {
        if (!valid) { throw new IllegalArgumentException(message); }
    }

    private static void strict(String[] fields) {
        for (String field : fields) {
            requireInput(field.equals(field.strip()), "Surrounding spaces are forbidden");
        }
    }

    private static void add(Order order, String[] fields) {
        strict(fields);
        Product product = new Product(fields[0], fields[1], Double.parseDouble(fields[2]));
        order.addProduct(product, Integer.parseInt(fields[3]));
    }

    private static void interactive() {
        Order o = SERVICE.createOrder(EMPLOYEE);
        System.out.println("add;id;name;price;quantity | remove;id | items | total | rounded | confirm | new | exit");
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                if (line.isEmpty() || line.equals("exit")) { break; }
                try {
                    String[] fields = line.split(";", -1);
                    strict(fields);
                    switch (fields[0]) {
                        case "add":
                            requireInput(fields.length == 5, "Use add;id;name;price;quantity");
                            add(o, new String[] {fields[1], fields[2], fields[3], fields[4]});
                            System.out.println("OK add"); break;
                        case "remove":
                            requireInput(fields.length == 2, "Use remove;id");
                            o.removeProduct(fields[1]); System.out.println("OK remove"); break;
                        case "items":
                            requireInput(fields.length == 1, "Use items");
                            for (OrderItem item : o.getItems()) {
                                System.out.printf(Locale.ROOT, "%s;%s;%.2f;qty=%d%n", item.getProduct().getId(),
                                        item.getProduct().getName(), item.getProduct().getPrice(), item.getQuantity());
                            }
                            break;
                        case "total":
                            requireInput(fields.length == 1, "Use total");
                            System.out.printf(Locale.ROOT, "positions=%d;total=%.0f%n", o.getItems().size(), o.total()); break;
                        case "rounded":
                            requireInput(fields.length == 1, "Use rounded");
                            System.out.println("rounded=" + SERVICE.addRoundedTotal(o)); break;
                        case "confirm":
                            requireInput(fields.length == 1, "Use confirm");
                            o.confirm(); System.out.println("status=" + o.getStatus()); break;
                        case "new":
                            requireInput(fields.length == 1, "Use new");
                            o = SERVICE.createOrder(EMPLOYEE); System.out.println("status=DRAFT"); break;
                        default: throw new IllegalArgumentException("Unknown command: " + fields[0]);
                    }
                } catch (IllegalArgumentException | IllegalStateException e) {
                    System.out.println("ERROR: " + e.getMessage());
                }
            }
        }
    }
}
