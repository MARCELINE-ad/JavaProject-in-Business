@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
where javac >nul 2>nul
if errorlevel 1 (
  echo JDK 17+ is required. Add its bin directory to PATH.
  exit /b 2
)
if not exist "out" mkdir "out"
javac -J-Dfile.encoding=UTF-8 --release 17 -encoding UTF-8 -Xlint:all -Werror -d "out" src/ru/edu/pr06/Category.java src/ru/edu/pr06/MovementType.java src/ru/edu/pr06/StockMovement.java src/ru/edu/pr06/StockItem.java src/ru/edu/pr06/Warehouse.java src/ru/edu/pr06/SelfCheck.java
if errorlevel 1 exit /b %errorlevel%
jar --create --file "practice9-variant9.jar" --main-class ru.edu.pr06.SelfCheck -C out .
exit /b %errorlevel%
