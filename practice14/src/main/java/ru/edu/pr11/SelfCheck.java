package ru.edu.pr11;

import java.nio.file.Path;

public class SelfCheck {
    private static int passed;
    private static double calculate(double salary, double kpi, int rating, int years) {
        return new BonusCalculator().calculate(new EmployeePerformance(salary, kpi, rating, years));
    }
    private static void check(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
        passed++;
        System.out.println("PASS " + passed + " | " + name);
    }
    private static boolean near(double actual, double expected) { return Math.abs(actual - expected) < 1e-7; }
    private static void rejects(String name, Runnable action) {
        try { action.run(); } catch (IllegalArgumentException ex) { check(name, true); return; }
        throw new AssertionError("Expected IllegalArgumentException: " + name);
    }
    private static void baseTests() {
        EmployeePerformance p = new EmployeePerformance(100_000, 80, 4, 2);
        check("01 record accessors", p.salary()==100_000 && p.kpiPercent()==80 && p.rating()==4 && p.years()==2);
        check("02 typical bonus", near(new BonusCalculator().calculate(p), 15_000));
        check("03 KPI below 80", near(calculate(100_000,79.99,4,2),5_000));
        check("04 KPI exactly 80", near(calculate(100_000,80,4,2),15_000));
        check("05 rating bonus", near(calculate(100_000,80,5,2),20_000));
        check("06 senior bonus", near(calculate(100_000,80,4,6),17_000));
        check("07 composition with variant cap", near(calculate(100_000,80,5,6),20_000));
        rejects("08 negative salary", () -> calculate(-1,80,4,2));
        rejects("09 negative KPI", () -> calculate(100_000,-1,4,2));
        rejects("10 rating=0", () -> calculate(100_000,80,0,2));
        rejects("11 rating=6", () -> calculate(100_000,80,6,2));
        rejects("12 negative years", () -> calculate(100_000,80,4,-1));
        check("13 zero salary", calculate(0,80,5,6)==0);
        check("14 independent calculator instances", near(calculate(100_000,0,1,0),5000));
        rejects("15 isolated invalid rating regression", () -> calculate(100_000,100,10,6));
        check("16 parameter table of KPI boundary", addParameterizedBoundaryTest());
        rejects("17 exceptions for invalid data", () -> calculate(100_000,101,4,2));
        check("18 composition below cap", near(calculate(50_000,80,5,6),11_000));
    }
    // Аналог набора параметров JUnit для быстрой проверки без внешних библиотек.
    public static boolean addParameterizedBoundaryTest() {
        double[][] rows = {{0,5000},{79.99,5000},{80,15000},{80.01,15000},{100,15000}};
        for (double[] row : rows) if (!near(calculate(100_000,row[0],4,2),row[1])) return false;
        return true;
    }
    private static void variantTests() {
        check("A1 below cap remains unchanged", near(calculate(99_995,100,5,0),19_999));
        check("A2 above cap becomes 20000", near(calculate(100_005,100,5,0),20_000));
        check("B1 parameterized boundary cases", addParameterizedBoundaryTest());
        check("B2 cap does not hide KPI boundary", near(calculate(10_000,79.99,4,0),500)
                && near(calculate(10_000,80,4,0),1500));
    }
    private static void extraTests() {
        check("exact cap", near(calculate(100_000,100,5,0),20_000));
        check("years=5 no senior bonus", near(calculate(100_000,80,4,5),15_000));
        check("rating=1 accepted", near(calculate(100_000,0,1,0),5000));
        check("finite huge salary capped", calculate(Double.MAX_VALUE,100,5,6)==20_000);
        rejects("NaN salary", () -> calculate(Double.NaN,80,4,2));
        rejects("infinite salary", () -> calculate(Double.POSITIVE_INFINITY,80,4,2));
        rejects("NaN KPI", () -> calculate(100_000,Double.NaN,4,2));
        rejects("null performance", () -> new BonusCalculator().calculate(null));
        rejects("CSV number format", () -> BonusConsole.parse("x;80;4;2"));
        rejects("CSV missing field", () -> BonusConsole.parse("100;80;4"));
    }
    public static void main(String[] args) throws Exception {
        if (args.length>0 && args[0].equals("--interactive")) { BonusConsole.interactive(); return; }
        if (args.length>0 && args[0].equals("--csv")) {
            if(args.length!=2) throw new IllegalArgumentException("--csv <file>");
            BonusConsole.importCsv(Path.of(args[1])); return;
        }
        baseTests(); variantTests(); extraTests();
        System.out.println("RESULT: " + passed + "/" + passed + " PASS");
    }
}
