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
javac -J-Dfile.encoding=UTF-8 --release 17 -encoding UTF-8 -Xlint:all -Werror -d "out" src/ru/edu/pr07/DeliveryType.java src/ru/edu/pr07/DeliveryRequest.java src/ru/edu/pr07/DeliveryPolicy.java src/ru/edu/pr07/StandardCourierPolicy.java src/ru/edu/pr07/ExpressPolicy.java src/ru/edu/pr07/PickupPolicy.java src/ru/edu/pr07/ScheduledPolicy.java src/ru/edu/pr07/DeliveryPolicyFactory.java src/ru/edu/pr07/DeliveryService.java src/ru/edu/pr07/SelfCheck.java
if errorlevel 1 exit /b %errorlevel%
jar --create --file "practice10-variant9.jar" --main-class ru.edu.pr07.SelfCheck -C out .
exit /b %errorlevel%
