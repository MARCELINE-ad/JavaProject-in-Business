# Практическая работа №6 по Java

Студент: Другов Артём. Группа: ЭФБО-17-25. Вариант: 9.

Проект доработан из starter_project, приложенного преподавателем.
Пакет ru.edu.pr03 сохранён. Maven и сторонние библиотеки не нужны.
Требуется JDK 17 или новее; проверено на JDK 21.

## Сборка и проверки в Windows PowerShell

Открыть терминал в этой папке starter_project.

```powershell
javac -encoding UTF-8 -d out src/ru/edu/pr03/*.java
java -cp out ru.edu.pr03.SelfCheck
```

Ожидается TOTAL: 44 PASS, 0 FAIL: 19 unit-проверок и 25 проверок из CSV.
При любой неуспешной проверке программа завершится с ненулевым кодом.
Можно также выполнить .\run_selfcheck.bat.

## Интерактивный режим для защиты

```powershell
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp out ru.edu.pr03.SelfCheck --interactive
```

Вводить четыре значения без пробелов: amount;urgent;risk;personal.
Например: 10000;true;HIGH;false -> URGENT_DIRECTOR.
Пример с персональными данными: 10000;true;HIGH;true -> SECURITY_REVIEW.
Ввод exit или пустой строки завершает режим. После ошибки можно продолжить ввод.

## Проверки из другого CSV

```powershell
java -cp out ru.edu.pr03.SelfCheck --csv data/sample.csv
```

Формат: amount;urgent;risk;personal;expected. Кодировка UTF-8.
Комментарии начинаются с #; пустые строки пропускаются.
expected - имя маршрута или ERROR, если ожидается IllegalArgumentException.
Ожидание проверяется отдельно: неизвестное имя маршрута всегда означает FAIL.
Булевы значения строго true/false; регистр RiskLevel важен.
Surrounding-пробелы и лишние поля запрещены. split(";", -1) сохраняет пустые поля.
В строке 10000;true;LOW;false;;ERROR лишний разделитель перед ERROR намеренный.
Строковое null передаёт null в route и проверяет его защитное условие.

## Правила варианта 9

Сначала проверяются контракты amount >= 0 и risk != null.
Далее: personal -> SECURITY_REVIEW;
HIGH и !urgent -> DIRECTOR_REVIEW;
urgent и HIGH -> URGENT_DIRECTOR;
amount >= FINANCE_LIMIT -> FINANCE_REVIEW;
urgent и amount < FINANCE_LIMIT -> FAST_TRACK;
иначе STANDARD.

Уточнение R2 необходимо: исходное условие risk == HIGH перехватывало бы
срочную заявку до нового правила, указанного между R2 и R3.
Это разрешение неоднозначности задания описано в DECISIONS.md и отчёте.
Новый public-метод addUrgentDirectorFlag используется внутри route.

## Файлы

- src/ru/edu/pr03/ - четыре исходных Java-файла.
- data/sample.csv - контрольные данные, включая 4 строки варианта и ошибки формата.
- diagrams/activity.dot и activity.png - итоговый алгоритм route.
- diagrams/class.dot и class.png - модель классов и enum.
- DECISIONS.md - решения, контрольные вопросы и анализ ошибочного порядка if.
- REPORT.pdf - отчёт по пункту 11 с полями для зачётной книжки, даты и GitHub.
- evidence/ - фактические результаты запусков.
- SCREENSHOTS.md - моменты для скриншотов и сценарий защиты.

## Linux и macOS

```bash
bash run_selfcheck.sh
bash run_selfcheck.sh --interactive
```

## Перед сдачей

Вписать оставшиеся реквизиты в отчёт. Создать публичный репозиторий
pr6-drugov-a, загрузить содержимое этой папки и добавить его ссылку в отчёт.
Коммиты выполнять от своей учётной записи с префиксом PR6:.
Папка out и файлы *.class исключены из Git.
Отчёт разместить на доступном облачном ресурсе и передать публичную ссылку в СДО.
Репозиторий и облачная публикация не создавались автоматически.
