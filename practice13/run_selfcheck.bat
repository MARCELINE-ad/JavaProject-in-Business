@echo off
chcp 65001 >nul
setlocal
pushd "%~dp0"
if not exist build mkdir build
javac -encoding UTF-8 --release 17 -d build "src/ru/edu/pr10/Booking.java" "src/ru/edu/pr10/BookingConsole.java" "src/ru/edu/pr10/BookingRepository.java" "src/ru/edu/pr10/BookingService.java" "src/ru/edu/pr10/SelfCheck.java"
if errorlevel 1 (popd & exit /b 1)
java -Dfile.encoding=UTF-8 -cp build ru.edu.pr10.SelfCheck %*
set "result=%errorlevel%"
if "%~1"=="" pause
popd
exit /b %result%
