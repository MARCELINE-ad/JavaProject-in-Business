package ru.edu.pr11;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow; 
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BonusCalculatorTest {
    private BonusCalculator calculator;

    @BeforeEach
    void setUp() { calculator = new BonusCalculator(); }

    @Test
    void negativeSalaryMustBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(-1,80,4,2)));
    }

    @Test
    void negativeKpiMustBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(100_000,-1,4,2)));
    }

    @Test
    void kpiAboveHundredMustBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(100_000,100.01,4,2)));
    }

    @Test
    void ratingBelowOneMustBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(100_000,80,0,2)));
    }

    @Test
    void ratingAboveFiveMustBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(100_000,80,6,2)));
    }

    @Test
    void negativeYearsMustBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(100_000,80,4,-1)));
    }

    @Test
    void boundaryBelowEightyPercent() {
        assertEquals(5000, calculator.calculate(new EmployeePerformance(100_000,79.99,4,2)), 1e-7);
    }

    @Test
    void boundaryAtEightyPercent() {
        assertEquals(15_000, calculator.calculate(new EmployeePerformance(100_000,80,4,2)), 1e-7);
    }

    @Test
    void ratingBonusTest() {
        assertEquals(10_000, calculator.calculate(new EmployeePerformance(100_000,0,5,0)), 1e-7);
    }

    @Test
    void yearsExactlyFiveDoNotAddBonus() {
        assertEquals(15_000, calculator.calculate(new EmployeePerformance(100_000,80,4,5)), 1e-7);
    }

    @Test
    void yearsSixAddBonus() {
        assertEquals(17_000, calculator.calculate(new EmployeePerformance(100_000,80,4,6)), 1e-7);
    }

    @Test
    void rateCompositionTest() {
        // Меньший оклад: ограничение не должно скрывать ошибки сложения.
        assertEquals(11_000, calculator.calculate(new EmployeePerformance(50_000,80,5,6)), 1e-7);
    }

    @Test
    void zeroSalaryIsAccepted() {
        assertEquals(0, assertDoesNotThrow(
                () -> calculator.calculate(new EmployeePerformance(0,100,5,6))), 1e-7);
    }

    @Test
    void maximumBonusIsCapped() {
        assertEquals(20_000, calculator.calculate(new EmployeePerformance(100_000,100,5,6)), 1e-7);
    }

    @Test
    void exactCapIsIncluded() {
        assertEquals(20_000, calculator.calculate(new EmployeePerformance(100_000,100,5,0)), 1e-7);
    }

    @Test
    void belowCapIsUnchanged() {
        assertEquals(19_999, calculator.calculate(new EmployeePerformance(99_995,100,5,0)), 1e-7);
    }

    @Test
    void aboveCapIsTruncated() {
        assertEquals(20_000, calculator.calculate(new EmployeePerformance(100_005,100,5,0)), 1e-7);
    }

    @ParameterizedTest(name = "KPI={0}, bonus={1}")
    @CsvSource({"0,5000", "79.99,5000", "80,15000", "80.01,15000", "100,15000"})
    void addParameterizedBoundaryTest(double kpi, double expected) {
        // Часть Б варианта 9: аргументы задаёт JUnit, а не внешнее состояние.
        assertEquals(expected, calculator.calculate(new EmployeePerformance(100_000,kpi,4,2)), 1e-7);
    }

    @Test
    void nullPerformanceIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(null));
    }

    @Test
    void nanSalaryIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(Double.NaN,80,4,2)));
    }

    @Test
    void infiniteSalaryIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(Double.POSITIVE_INFINITY,80,4,2)));
    }

    @Test
    void nanKpiIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(new EmployeePerformance(100_000,Double.NaN,4,2)));
    }

    @Test
    void calculatorDoesNotKeepPreviousState() {
        assertEquals(20_000, calculator.calculate(new EmployeePerformance(100_000,100,5,6)), 1e-7);
        assertEquals(5000, calculator.calculate(new EmployeePerformance(100_000,0,1,0)), 1e-7);
    }
}
