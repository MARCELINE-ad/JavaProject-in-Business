@echo off
chcp 65001 >nul
setlocal
pushd "%~dp0"
if not exist build mkdir build
javac -encoding UTF-8 --release 17 -d build "src/main/java/ru/edu/pr11/BonusCalculator.java" "src/main/java/ru/edu/pr11/BonusConsole.java" "src/main/java/ru/edu/pr11/EmployeePerformance.java" "src/main/java/ru/edu/pr11/SelfCheck.java"
if errorlevel 1 (popd & exit /b 1)
java -Dfile.encoding=UTF-8 -cp build ru.edu.pr11.SelfCheck %*
set "result=%errorlevel%"
if "%~1"=="" pause
popd
exit /b %result%
