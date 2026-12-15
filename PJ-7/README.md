# Практическая работа №7 по Java

Студент: Другов Артём. Группа: ЭФБО-17-25. Вариант: 9.
Доработан starter_project из архива преподавателя. Требуется JDK 17+, проверено на JDK 21.
Пакет ru.edu.pr04 сохранён из архива и итоговой структуры раздела 7.
Упоминание pr03 в промежуточных разделах PDF принято за опечатку.

## Сборка и запуск

Откройте PowerShell в этой папке starter_project:

```powershell
javac -encoding UTF-8 -d out src/ru/edu/pr04/*.java
java -cp out ru.edu.pr04.SelfCheck
```

Итог: TOTAL: 60 PASS, 0 FAIL. 38 проверок из кода и 22 из CSV.
Можно запустить .\run_selfcheck.bat. На Linux/macOS: bash run_selfcheck.sh.
Любой FAIL даёт ненулевой код завершения. Внешние библиотеки и Maven не используются.

## Вариант 9

Order.total() суммирует lineTotal и один раз применяет Math.round к общей сумме.
Сигнатура double total() сохранена; итог имеет целое значение типа double.
Пример: 10.49 + 10.49 = 20.98, результат 21.0, а не 20.0.
OrderService.addRoundedTotal(Order) возвращает long через Math.round(order.total()).
Пример: цена 22.50 и quantity=1 дают total()=23.0 и addRoundedTotal()=23L.

## Интерактивный режим

```powershell
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp out ru.edu.pr04.SelfCheck --interactive
```

Команды без surrounding-пробелов:

```text
add;P1;Mouse;10.49;1
add;P1;Mouse;10.49;1
items
total
rounded
confirm
remove;P1
new
exit
```

add добавляет или объединяет товар по id; у существующей позиции сохраняется исходный Product.
remove;id удаляет позицию (несуществующий id оставляет заказ без изменений).
total показывает число позиций и округлённый итог; rounded - новый метод части Б.
confirm запрещает дальнейшие add, remove и повторный confirm.
new создаёт новый черновик. exit, пустая строка и EOF завершают ввод.
После ошибочной команды можно продолжить работу.

## CSV

Формат UTF-8: productId;name;price;quantity;expected. Комментарии начинаются с #.
expected: OK:qty=N; OK:merged,qty=N; merged; SKIP:<начало сообщения>;
ERROR:IllegalStateException. Неизвестное ожидание всегда означает FAIL.
TOTAL;positions=N;sum=X проверяет число уникальных позиций, округлённую сумму и часть Б.
Дополнительно поддерживается CONFIRM;OK или CONFIRM;ERROR:IllegalStateException
для проверки последующих операций на подтверждённом заказе.
TOTAL и CONFIRM - зарезервированные служебные строки CSV.
Вариант 9 сохраняет quantity в [1,100]; пример приложения А для варианта 1 исправлен.
Итог базовых продуктов пересчитан: 8 позиций и 378940 до дробных дополнений.
В sample.csv включены четыре дробные цены и контроль суммы после каждой строки.

Другой CSV можно проверить без перекомпиляции:

```powershell
java -cp out ru.edu.pr04.SelfCheck --csv data/sample.csv
```

## Инкапсуляция

В Order.getItems() создаются копии изменяемых OrderItem, затем List.copyOf(snapshot).
Поэтому внешний код не меняет ни состав заказа, ни количество через возвращённые позиции.
Product имеет private final поля; Employee сохранён как record.
Некорректное объединение не меняет старое количество. Переполнение int в increase исключено.

## Состав проекта

- src/ru/edu/pr04/ - семь Java-файлов.
- data/sample.csv - 22 проверки, включая TOTAL.
- diagrams/ - обе итоговые диаграммы в DOT и PNG.
- DECISIONS.md - решения, контрольные вопросы и анализ нарушения инкапсуляции.
- REPORT.docx - редактируемый отчёт по пункту 11.
- evidence/ - фактический вывод проверок и интерактивного режима.
- SCREENSHOTS.md - сценарий скриншотов для защиты.

## Перед сдачей

Вписать номер зачётной книжки, дату и GitHub в отчёт.
Создать публичный репозиторий pr7-drugov-a и загрузить содержимое этой папки.
Коммиты выполнять от своей учётной записи с префиксом PR7:.
out и *.class исключены из Git. Отчёт опубликовать на доступном облаке или GitHub
и передать публичную ссылку в СДО. Публикация автоматически не выполнялась. ZIP не создавался.
