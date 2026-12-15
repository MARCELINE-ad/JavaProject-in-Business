@echo off
setlocal
cd /d "%~dp0"
call run_selfcheck.bat --interactive %*
exit /b %errorlevel%
