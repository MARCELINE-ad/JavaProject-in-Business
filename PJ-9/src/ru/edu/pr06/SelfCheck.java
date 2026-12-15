package ru.edu.pr06;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Единственная точка входа и автономный тестовый раннер без сторонних библиотек. */
public class SelfCheck {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                unitChecks();
                Warehouse wh = catalogChecks(Path.of("data/sample.csv"));
                operationChecks(Path.of("data/operations.csv"), wh);
            } else if (args.length == 1 && args[0].equals("--unit")) {
                unitChecks();
            } else if (args.length == 2 && args[0].equals("--csv")) {
                catalogChecks(Path.of(args[1]));
            } else if (args.length == 3 && args[0].equals("--csv")) {
                Warehouse wh = catalogChecks(Path.of(args[1]));
                operationChecks(Path.of(args[2]), wh);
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
        System.out.println("SelfCheck [--unit | --csv CATALOG [OPERATIONS] | --interactive | --help]");
        System.out.println("No args: unit + data/sample.csv + data/operations.csv. Exit: 0 success, 1 FAIL, 2 input/IO error.");
    }

    private static final String[] NAMES = {
        "constructor valid quantity=12", "constructor negative quantity", "increase by 5",
        "increase zero rejected", "decrease by 5", "decrease beyond stock",
        "addItem valid", "addItem duplicate code", "addItem null", "receive +5 and journal",
        "receive missing code", "issue 3 and journal", "issue beyond stock", "issue missing code",
        "findByCategory two computers", "findByCategory absent NETWORK", "find result list is independent",
        "totalsByCategory three categories", "variant A receive zero rejected",
        "variant A issue zero rejected", "variant B empty history count=0",
        "variant B receive and issue count=2", "constructor null code", "constructor blank code",
        "constructor null name", "constructor blank name", "constructor null category",
        "constructor zero quantity", "increase negative", "decrease zero", "decrease negative",
        "decrease exact stock -> zero", "receive negative", "issue negative", "receive integer overflow",
        "increase integer overflow", "duplicate preserves original item", "empty totals",
        "represented category with zero quantity", "totals map is independent", "equals uses only code",
        "equals rejects other code/null/type", "HashSet deduplicates by code", "hashCode stable after quantity change",
        "variant B counts argument warehouse", "variant B null warehouse rejected", "find null category rejected",
        "receive null code rejected", "all StockItem getters", "record StockMovement equality and accessors",
        "enum categories and invalid value", "failed operations do not enter journal", "category total overflow",
        "variant A zero rejected before code lookup", "zero-stock item remains registered", "issue maximum integer quantity"
    };

    private static void unitChecks() {
        for (int n = 1; n <= NAMES.length; n++) {
            try {
                unit(n);
                result(true, "unit/" + n + " " + NAMES[n-1]);
            } catch (Exception | AssertionError e) {
                result(false, "unit/" + n + " " + NAMES[n-1] + ": " + e.getMessage());
            }
        }
    }

    private static StockItem item() { return new StockItem("NB-01", "Notebook", Category.COMPUTER, 12); }
    private static Warehouse warehouse() { Warehouse wh = new Warehouse(); wh.addItem(item()); return wh; }

    private static void unit(int n) {
        StockItem x = item();
        Warehouse wh = warehouse();
        switch (n) {
            // 1-6: конструктор и операции StockItem, таблица раздела 5.6.
            case 1: equal(12, x.getQuantity()); break;
            case 2: invalidItem("X", "Y", Category.COMPUTER, -1); break;
            case 3: x.increase(5); equal(17, x.getQuantity()); break;
            case 4: itemError(x, "increase", 0); break;
            case 5: x.decrease(5); equal(7, x.getQuantity()); break;
            case 6: itemError(x, "decrease", 13); break;
            // 7-14: каталог, приход/выдача и журнал успешных операций.
            case 7: equal(1, wh.itemsCount()); equal(0, wh.movementsCount()); break;
            case 8: duplicateError(wh); break;
            case 9:
                try { wh.addItem(null); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { equal(1, wh.itemsCount()); } break;
            case 10:
                wh.receive("NB-01", 5); equal(17, lookup(wh,"NB-01").getQuantity()); equal(1,wh.movementsCount()); break;
            case 11: warehouseError(wh, "receive", "XX-99", 5, "code not found"); break;
            case 12:
                wh.issue("NB-01", 3); equal(9,lookup(wh,"NB-01").getQuantity()); equal(1,wh.movementsCount()); break;
            case 13: warehouseError(wh, "issue", "NB-01", 100, "cannot become negative"); break;
            case 14: warehouseError(wh, "issue", "XX-99", 3, "code not found"); break;
            // 15-18: выборка, независимость списка и агрегирование по категориям.
            case 15:
                wh.addItem(new StockItem("PC-02","PC",Category.COMPUTER,2));
                equal(2,wh.findByCategory(Category.COMPUTER).size()); break;
            case 16: equal(List.of(),wh.findByCategory(Category.NETWORK)); break;
            case 17:
                List<StockItem> found=wh.findByCategory(Category.COMPUTER);
                check(found instanceof ArrayList,"expected new ArrayList");
                found.clear(); found.add(new StockItem("OTHER","Other",Category.COMPUTER,1));
                equal(1,wh.itemsCount()); equal("NB-01",wh.findByCategory(Category.COMPUTER).get(0).getCode()); break;
            case 18:
                wh.addItem(new StockItem("MN-01","Monitor",Category.DISPLAY,7));
                wh.addItem(new StockItem("KB-01","Keyboard",Category.PERIPHERAL,20));
                equal(Map.of(Category.COMPUTER,12,Category.DISPLAY,7,Category.PERIPHERAL,20),wh.totalsByCategory()); break;
            // 19-22: обязательные две проверки части А и две части Б варианта 9.
            case 19: warehouseError(wh,"receive","NB-01",0,"quantity must be > 0"); break;
            case 20: warehouseError(wh,"issue","NB-01",0,"quantity must be > 0"); break;
            case 21: equal(0,wh.addMovementsCount(wh)); break;
            case 22:
                wh.receive("NB-01",5); wh.issue("NB-01",3); equal(2,wh.addMovementsCount(wh)); break;
            // Дополнительные границы, инварианты и свойства коллекций.
            case 23: invalidItem(null,"Y",Category.COMPUTER,1); break;
            case 24: invalidItem(" \t ","Y",Category.COMPUTER,1); break;
            case 25: invalidItem("X",null,Category.COMPUTER,1); break;
            case 26: invalidItem("X"," \t ",Category.COMPUTER,1); break;
            case 27: invalidItem("X","Y",null,1); break;
            case 28: equal(0,new StockItem("Z","Zero",Category.NETWORK,0).getQuantity()); break;
            case 29: itemError(x,"increase",-1); break;
            case 30: itemError(x,"decrease",0); break;
            case 31: itemError(x,"decrease",-1); break;
            case 32: x.decrease(12); equal(0,x.getQuantity()); break;
            case 33: warehouseError(wh,"receive","NB-01",-1,"quantity must be > 0"); break;
            case 34: warehouseError(wh,"issue","NB-01",-1,"quantity must be > 0"); break;
            case 35:
                wh = new Warehouse(); wh.addItem(new StockItem("MAX","Max",Category.COMPUTER,Integer.MAX_VALUE));
                warehouseError(wh,"receive","MAX",1,"int range"); break;
            case 36: itemError(new StockItem("MAX","Max",Category.COMPUTER,Integer.MAX_VALUE),"increase",1); break;
            case 37:
                StockItem before=lookup(wh,"NB-01"); duplicateError(wh);
                check(before==lookup(wh,"NB-01"),"duplicate replaced original reference");
                equal("Notebook",before.getName()); equal(12,before.getQuantity()); break;
            case 38: equal(Map.of(),new Warehouse().totalsByCategory()); break;
            case 39:
                wh=new Warehouse(); wh.addItem(new StockItem("Z","Zero",Category.DISPLAY,0));
                equal(Map.of(Category.DISPLAY,0),wh.totalsByCategory()); break;
            case 40:
                Map<Category,Integer> totals=wh.totalsByCategory(); totals.clear(); totals.put(Category.NETWORK,999);
                equal(Map.of(Category.COMPUTER,12),wh.totalsByCategory()); break;
            case 41: equal(x,new StockItem("NB-01","Other",Category.NETWORK,99)); break;
            case 42:
                check(!x.equals(new StockItem("NB-02","Notebook",Category.COMPUTER,12)),"different code");
                check(!x.equals(null) && !x.equals("NB-01"),"null/type"); check(x.equals(x),"reflexivity"); break;
            case 43:
                HashSet<StockItem> set=new HashSet<>(); set.add(x); set.add(new StockItem("NB-01","Other",Category.DISPLAY,2));
                equal(1,set.size()); equal(x.hashCode(),new StockItem("NB-01","Other",Category.NETWORK,1).hashCode()); break;
            case 44:
                HashSet<StockItem> stable=new HashSet<>(); stable.add(x); int hash=x.hashCode(); x.increase(3);
                equal(hash,x.hashCode()); check(stable.contains(x),"hash bucket changed"); break;
            case 45:
                Warehouse other=warehouse(); other.receive("NB-01",1);
                equal(1,new Warehouse().addMovementsCount(other)); equal(0,wh.movementsCount()); break;
            case 46:
                try { wh.addMovementsCount(null); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { equal(0,wh.movementsCount()); } break;
            case 47:
                try { wh.findByCategory(null); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { equal(1,wh.itemsCount()); } break;
            case 48: warehouseError(wh,"receive",null,1,"code not found"); break;
            case 49:
                equal("NB-01",x.getCode()); equal("Notebook",x.getName()); equal(Category.COMPUTER,x.getCategory()); equal(12,x.getQuantity()); break;
            case 50:
                StockMovement m=new StockMovement("NB-01",MovementType.RECEIVE,5);
                equal(m,new StockMovement("NB-01",MovementType.RECEIVE,5)); equal("NB-01",m.itemCode());
                equal(MovementType.RECEIVE,m.type()); equal(5,m.quantity());
                check(!m.equals(new StockMovement("NB-01",MovementType.ISSUE,5)),"movement type lost"); break;
            case 51:
                equal(4,Category.values().length);
                try { Category.valueOf("UNKNOWN"); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { /* неизвестная категория отклонена */ } break;
            case 52:
                wh.receive("NB-01",2); warehouseError(wh,"receive","NB-01",0,"quantity");
                wh.issue("NB-01",4); warehouseError(wh,"issue","NB-01",100,"negative");
                equal(10,lookup(wh,"NB-01").getQuantity()); equal(2,wh.addMovementsCount(wh)); break;
            case 53:
                wh=new Warehouse(); wh.addItem(new StockItem("A","A",Category.COMPUTER,Integer.MAX_VALUE));
                wh.addItem(new StockItem("B","B",Category.COMPUTER,1));
                try { wh.totalsByCategory(); throw new AssertionError("expected IAE"); }
                catch (IllegalArgumentException expected) { equal(2,wh.itemsCount()); equal(0,wh.movementsCount()); } break;
            case 54:
                warehouseError(wh,"receive","MISSING",0,"quantity must be > 0");
                warehouseError(wh,"issue","MISSING",0,"quantity must be > 0"); break;
            case 55:
                wh.issue("NB-01",12); equal(0,lookup(wh,"NB-01").getQuantity()); equal(1,wh.itemsCount()); equal(1,wh.movementsCount()); break;
            case 56:
                x=new StockItem("MAX","Max",Category.COMPUTER,Integer.MAX_VALUE);
                x.decrease(Integer.MAX_VALUE); equal(0,x.getQuantity()); break;
            default: throw new AssertionError("unknown unit " + n);
        }
    }

    private static void invalidItem(String code,String name,Category category,int q) {
        try { new StockItem(code,name,category,q); throw new AssertionError("expected IllegalArgumentException"); }
        catch (IllegalArgumentException expected) { /* ожидаемый тип */ }
    }

    private static void itemError(StockItem item,String action,int q) {
        int before=item.getQuantity();
        try {
            if (action.equals("increase")) { item.increase(q); } else { item.decrease(q); }
            throw new AssertionError("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) { equal(before,item.getQuantity()); }
    }

    private static void duplicateError(Warehouse wh) {
        int size=wh.itemsCount();
        try { wh.addItem(new StockItem("NB-01","Duplicate",Category.DISPLAY,3)); throw new AssertionError("expected IAE"); }
        catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("code already exists"),"duplicate message"); equal(size,wh.itemsCount());
        }
    }

    private static void warehouseError(Warehouse wh,String action,String code,int q,String message) {
        int count=wh.movementsCount(); int items=wh.itemsCount(); Map<Category,Integer> totals=wh.totalsByCategory();
        try {
            perform(wh,action,code,q); throw new AssertionError("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains(message),"unexpected message: " + expected.getMessage());
        }
        equal(count,wh.movementsCount()); equal(items,wh.itemsCount()); equal(totals,wh.totalsByCategory());
    }

    private static StockItem lookup(Warehouse wh,String code) {
        for (Category category:Category.values()) {
            for (StockItem item:wh.findByCategory(category)) {
                if (item.getCode().equals(code)) { return item; }
            }
        }
        return null;
    }

    private static void check(boolean ok,String message) { if (!ok) { throw new AssertionError(message); } }
    private static void equal(Object expected,Object actual) {
        if (!Objects.equals(expected,actual)) { throw new AssertionError("expected="+expected+", actual="+actual); }
    }
    private static void result(boolean ok,String message) {
        if (ok) { passed++; } else { failed++; }
        System.out.println((ok?"PASS ":"FAIL ")+message);
    }

    private static List<String> csvLines(Path path) throws IOException {
        List<String> lines=Files.readAllLines(path,StandardCharsets.UTF_8);
        if (!lines.isEmpty() && lines.get(0).startsWith("\uFEFF")) { lines.set(0,lines.get(0).substring(1)); }
        return lines;
    }

    private static String[] cells(String line,int min,int max) {
        String[] parts=line.split(";",-1);
        if (parts.length<min || parts.length>max) { throw new IllegalArgumentException("incorrect column count"); }
        for (String part:parts) {
            if (!part.equals(part.strip())) { throw new IllegalArgumentException("surrounding whitespace is forbidden"); }
        }
        return parts;
    }

    /** Один склад на весь каталог: повторные коды действительно проверяются как дубликаты. */
    private static Warehouse catalogChecks(Path path) throws IOException {
        Warehouse wh=new Warehouse(); boolean header=false; int n=0; int lineNumber=0;
        for (String line:csvLines(path)) {
            lineNumber++;
            if (line.isEmpty() || line.startsWith("#")) { continue; }
            if (!header) {
                if (!line.equals("code;name;category;quantity;expected") && !line.equals("code;name;category;quantity")) {
                    throw new IllegalArgumentException("invalid catalog header");
                }
                header=true; continue;
            }
            n++; String label="data/"+n+" line="+lineNumber;
            try {
                String[] p=cells(line,4,5);
                String expected=p.length==5?p[4]:"";
                if (!expected.isEmpty() && !expected.startsWith("OK:qty=") && !expected.startsWith("SKIP:")) {
                    throw new IllegalArgumentException("invalid expected");
                }
                if (expected.startsWith("OK:qty=")) { Integer.parseInt(expected.substring(7)); }
                if (expected.equals("SKIP:")) { throw new IllegalArgumentException("empty SKIP reason"); }
                int beforeItems=wh.itemsCount(); int beforeMoves=wh.movementsCount();
                Map<Category,Integer> beforeTotals=wh.totalsByCategory();
                String actual;
                try {
                    Category category;
                    try { category=Category.valueOf(p[2]); }
                    catch (IllegalArgumentException e) { throw new IllegalArgumentException("category not found: "+p[2]); }
                    int q;
                    try { q=Integer.parseInt(p[3]); }
                    catch (NumberFormatException e) { throw new IllegalArgumentException("quantity is not an integer"); }
                    StockItem item=new StockItem(p[0],p[1],category,q); wh.addItem(item);
                    actual="OK:qty="+item.getQuantity();
                } catch (IllegalArgumentException e) {
                    equal(beforeItems,wh.itemsCount()); equal(beforeMoves,wh.movementsCount()); equal(beforeTotals,wh.totalsByCategory());
                    actual="SKIP:"+e.getMessage();
                }
                boolean ok=expected.isEmpty()?actual.startsWith("OK:")
                    :expected.startsWith("SKIP:")?actual.startsWith("SKIP:") && actual.substring(5).contains(expected.substring(5))
                    :expected.equals(actual);
                result(ok,label+" "+p[0]+" expected="+(expected.isEmpty()?"load success":expected)+" actual="+actual);
            } catch (Exception | AssertionError e) { result(false,label+": "+e.getMessage()); }
        }
        if (!header || n==0) { throw new IllegalArgumentException("catalog requires header and cases"); }
        System.out.println("Catalog: items="+wh.itemsCount()+" movements="+wh.movementsCount());
        return wh;
    }

    /** Отдельный файл операций сохраняет исходный формат каталога из методички. */
    private static void operationChecks(Path path,Warehouse wh) throws IOException {
        boolean header=false; int n=0; int lineNumber=0;
        for (String line:csvLines(path)) {
            lineNumber++;
            if (line.isEmpty() || line.startsWith("#")) { continue; }
            if (!header) {
                if (!line.equals("action;code;quantity;expected")) { throw new IllegalArgumentException("invalid operations header"); }
                header=true; continue;
            }
            n++; String label="operation/"+n+" line="+lineNumber;
            try {
                String[] p=cells(line,4,4);
                if (!p[0].equals("RECEIVE") && !p[0].equals("ISSUE") && !p[0].equals("COUNT")) {
                    throw new IllegalArgumentException("unknown action: "+p[0]);
                }
                int q=Integer.parseInt(p[2]); String expected=p[3];
                if (!expected.equals("ERROR:IAE") && !expected.equals("ERROR:IllegalArgumentException")
                        && !expected.matches("OK:qty=[0-9]+,movements=[0-9]+") && !expected.matches("OK:movements=[0-9]+")) {
                    throw new IllegalArgumentException("invalid expected");
                }
                if (p[0].equals("COUNT") && (!p[1].isEmpty() || q!=0 || !expected.startsWith("OK:movements="))) {
                    throw new IllegalArgumentException("COUNT requires empty code, quantity=0 and OK:movements=N");
                }
                int beforeCount=wh.movementsCount(); Map<Category,Integer> beforeTotals=wh.totalsByCategory();
                String actual;
                try {
                    if (p[0].equals("COUNT")) { actual="OK:movements="+wh.addMovementsCount(wh); }
                    else {
                        perform(wh,p[0].toLowerCase(java.util.Locale.ROOT),p[1],q);
                        actual="OK:qty="+lookup(wh,p[1]).getQuantity()+",movements="+wh.addMovementsCount(wh);
                    }
                } catch (IllegalArgumentException e) {
                    equal(beforeCount,wh.movementsCount()); equal(beforeTotals,wh.totalsByCategory()); actual="ERROR:IAE";
                }
                result(expected.replace("ERROR:IllegalArgumentException","ERROR:IAE").equals(actual),
                        label+" "+p[0]+" "+p[1]+" expected="+expected+" actual="+actual);
            } catch (Exception | AssertionError e) { result(false,label+": "+e.getMessage()); }
        }
        if (!header || n==0) { throw new IllegalArgumentException("operations require header and cases"); }
    }

    private static void perform(Warehouse wh,String action,String code,int q) {
        if (action.equals("receive")) { wh.receive(code,q); }
        else if (action.equals("issue")) { wh.issue(code,q); }
        else { throw new IllegalArgumentException("unknown action: "+action); }
    }

    private static void interactive() throws IOException {
        Warehouse wh=new Warehouse();
        System.out.println("Warehouse | variant 9 | empty catalog");
        System.out.println("add <code> <name> <category> <qty> | receive <code> <qty> | issue <code> <qty>");
        System.out.println("find <category> | totals | movements | exit (or empty line)");
        try (BufferedReader reader=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8))) {
            String line;
            while ((line=reader.readLine())!=null) {
                line=line.strip();
                if (line.isEmpty() || line.equalsIgnoreCase("exit")) { break; }
                try {
                    String[] p=line.split("\\s+");
                    switch (p[0]) {
                        case "add":
                            if (p.length<5) { throw new IllegalArgumentException("add code name category qty"); }
                            StringBuilder name=new StringBuilder(p[2]);
                            for (int i=3;i<p.length-2;i++) { name.append(' ').append(p[i]); }
                            wh.addItem(new StockItem(p[1],name.toString(),Category.valueOf(p[p.length-2]),Integer.parseInt(p[p.length-1])));
                            System.out.println("ADDED "+p[1]); break;
                        case "receive": case "issue":
                            if (p.length!=3) { throw new IllegalArgumentException(p[0]+" code qty"); }
                            perform(wh,p[0],p[1],Integer.parseInt(p[2]));
                            System.out.println("OK "+p[0]+" "+p[1]+" quantity="+lookup(wh,p[1]).getQuantity()); break;
                        case "find":
                            if (p.length!=2) { throw new IllegalArgumentException("find category"); }
                            TreeMap<String,StockItem> sorted=new TreeMap<>();
                            for (StockItem item:wh.findByCategory(Category.valueOf(p[1]))) { sorted.put(item.getCode(),item); }
                            for (StockItem item:sorted.values()) {
                                System.out.println(item.getCode()+" | "+item.getName()+" | "+item.getCategory()+" | qty="+item.getQuantity());
                            }
                            System.out.println("found="+sorted.size()); break;
                        case "totals":
                            if (p.length!=1) { throw new IllegalArgumentException("totals takes no arguments"); }
                            printTotals(wh); break;
                        case "movements":
                            if (p.length!=1) { throw new IllegalArgumentException("movements takes no arguments"); }
                            System.out.println("movements="+wh.addMovementsCount(wh)); break;
                        default: throw new IllegalArgumentException("unknown command: "+p[0]);
                    }
                } catch (RuntimeException e) {
                    System.out.println("ERROR "+e.getClass().getSimpleName()+": "+e.getMessage());
                }
                System.out.println("items="+wh.itemsCount()+" movements="+wh.movementsCount());
            }
        }
        System.out.println("Interactive session ended.");
    }

    private static void printTotals(Warehouse wh) {
        Map<Category,Integer> totals=wh.totalsByCategory();
        for (Category category:Category.values()) {
            if (totals.containsKey(category)) { System.out.println(category+"="+totals.get(category)); }
        }
        if (totals.isEmpty()) { System.out.println("totals={}"); }
    }
}
