@echo off
echo ========================================
echo TestLang++ Backend Server
echo ========================================
echo.

echo 1. Stopping any existing backends...
taskkill /f /im java.exe > nul 2>&1

echo 2. Starting backend server...
cd backend
javac BackendServer.java
if %errorlevel% neq 0 (
    echo Backend compilation failed!
    pause
    exit /b 1
)

echo.
echo Starting backend server on http://localhost:8080
echo Press Ctrl+C to stop the server
echo.

java BackendServer