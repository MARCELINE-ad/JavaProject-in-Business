# Фактическая проверка практической №10

Проверено в Windows 20.11.2026; JDK указан в environment.txt.

- build.txt — сборка --release 17 -encoding UTF-8 -Xlint:all -Werror, код 0.
- selfcheck.txt — основной запуск: 52 unit + 12 data = 64 PASS, 0 FAIL, код 0.
- appendix.txt — все 12 примеров приложения А: 12 PASS, код 0.
- interactive-demo.txt — вход и вывод четырёх типов, метода части Б, ошибок и продолжения работы.
- parser-negative.csv / .txt — восемь намеренно неверных строк: ожидается 8 FAIL и код 1.
- source-origin.txt — происхождение исходников, хеши оригинальных файлов и сохранённые компоненты.

Также проверены JAR, exit, пустая строка, EOF, код 2 при неверных аргументах/отсутствующем файле.
Весь исходный record DeliveryRequest, интерфейс DeliveryPolicy и PickupPolicy сохранены байт в байт.
Исходное тело DeliveryService.calculate сохранено; добавлен только требуемый public-метод части Б.
В исходниках нет Stream API, лямбд и method references; Factory не содержит формул.
