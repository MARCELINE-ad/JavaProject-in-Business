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
javac -J-Dfile.encoding=UTF-8 --release 17 -encoding UTF-8 -Xlint:all -Werror -d "out" src/ru/edu/pr08/Client.java src/ru/edu/pr08/ClientDraft.java src/ru/edu/pr08/ClientCsvParser.java src/ru/edu/pr08/ClientValidator.java src/ru/edu/pr08/ClientRepository.java src/ru/edu/pr08/ImportError.java src/ru/edu/pr08/ImportResult.java src/ru/edu/pr08/ClientImporter.java src/ru/edu/pr08/SelfCheck.java
if errorlevel 1 exit /b %errorlevel%
jar --create --file "practice11-variant9.jar" --main-class ru.edu.pr08.SelfCheck -C out .
exit /b %errorlevel%
