# Моменты для скриншотов

1. Product: проверки id, name, price. OrderItem: диапазон и безопасное increase.
2. Order.total: Math.round после цикла. OrderService: addRoundedTotal с типом long.
3. После запуска SelfCheck: PASS unit/ и variant/; затем extra/, data/ и TOTAL: 60 PASS, 0 FAIL.
4. В --interactive: добавить P1 дважды, показать items, total и rounded.
5. Подтвердить заказ, вызвать add/remove/confirm: показать запрет изменений.
6. Открыть обе диаграммы и объяснить обратное ребро цикла и округление общей суммы.

Полный воспроизводимый ввод сохранён в evidence/interactive-input.txt.
В отчёте приведён фактический текст вывода; при желании замените его своими скриншотами.
