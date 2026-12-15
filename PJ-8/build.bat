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
javac -J-Dfile.encoding=UTF-8 --release 17 -encoding UTF-8 -Xlint:all -Werror -d "out" src/ru/edu/pr05/TripStatus.java src/ru/edu/pr05/BusinessTrip.java src/ru/edu/pr05/BusinessTripService.java src/ru/edu/pr05/SelfCheck.java
set "compile_result=%errorlevel%"
if not "%compile_result%"=="0" exit /b %compile_result%
jar --create --file "practice8-variant9.jar" --main-class ru.edu.pr05.SelfCheck -C out .
exit /b %errorlevel%
