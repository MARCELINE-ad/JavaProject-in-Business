# Скриншоты и защита

1. В редакторе показать ApprovalRoute и ApprovalRouter: URGENT_DIRECTOR,
   уточнение R2 и public-метод addUrgentDirectorFlag.
2. После сборки запустить SelfCheck: снять 19 строк PASS unit/ и variant/.
3. Снять строки PASS data/ и TOTAL: 44 PASS, 0 FAIL; при необходимости в двух кадрах.
4. Запустить --interactive и ввести последовательно:
   10000;true;HIGH;false
   10000;false;HIGH;false
   600000;true;HIGH;true
   500000;true;LOW;false
   -1;true;LOW;false
   10000;yes;LOW;false
   exit
   Снять результаты: URGENT_DIRECTOR, DIRECTOR_REVIEW, SECURITY_REVIEW,
   FINANCE_REVIEW, две ошибки. Показать, что после ошибки ввод продолжается.
5. Открыть обе PNG-диаграммы и показать соответствие ветвлений коду.

Фактический текст результатов уже включён в REPORT.pdf и сохранён в evidence/.
Для скриншотов используйте собственную консоль; изображения вывода не подменялись
выдуманными скриншотами. ZIP не требуется.
