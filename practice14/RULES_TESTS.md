# Связь правил и тестов — вариант 9

| Правило | Тестовые методы |
|---|---|
| R1: сложение коэффициентов | rateCompositionTest, ratingBonusTest, yearsSixAddBonus |
| R2: ошибочные значения | negativeSalaryMustBeRejected, negativeKpiMustBeRejected, kpiAboveHundredMustBeRejected, ratingBelowOneMustBeRejected, ratingAboveFiveMustBeRejected, negativeYearsMustBeRejected |
| R3: KPI 80 включён | boundaryBelowEightyPercent, boundaryAtEightyPercent, addParameterizedBoundaryTest |
| R4: независимость | @BeforeEach создаёт новый BonusCalculator; каждый тест создаёт EmployeePerformance |
| R5: отдельный тест на дефект | salary / KPI 80 / rating / years проверяются раздельно |
| Вариант А: не больше 20000 | maximumBonusIsCapped, exactCapIsIncluded, belowCapIsUnchanged, aboveCapIsTruncated |
| Вариант Б: параметризованная граница | addParameterizedBoundaryTest: пять строк @CsvSource |

Премия = min(20000, salary * (KPI>=80 ? 0.15 : 0.05 + надбавки)).
Скобки в описании формулы: сначала выбрать базовый коэффициент, затем прибавить
0.05 при rating==5 и 0.02 при years>5, затем умножить salary и ограничить результат.
Композиция отдельно проверяется при salary=50000, чтобы потолок не скрывал ошибку.
