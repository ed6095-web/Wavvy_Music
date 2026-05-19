@echo off
echo ============================================
echo   Wavvy YouTube Music Backend
echo ============================================
echo.

:: Check Python
python --version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Python not found. Please install Python 3.10+ from https://python.org
    pause
    exit /b 1
)

:: Install/update dependencies
echo [1/2] Installing dependencies...
python -m pip install -r "%~dp0requirements.txt" -q
echo Dependencies ready.
echo.

:: Get local IP
for /f "tokens=2 delims=:" %%a in ('ipconfig ^| findstr /i "IPv4"') do (
    set LOCALIP=%%a
    goto :found
)
:found
set LOCALIP=%LOCALIP: =%

echo [2/2] Starting server...
echo.
echo =============================================
echo  SERVER RUNNING!
echo.
echo  On your PC:     http://localhost:8000
echo  On your PHONE:  http://%LOCALIP%:8000
echo.
echo  >>> Update Constants.kt BASE_URL to:
echo  >>> http://%LOCALIP%:8000
echo =============================================
echo.
echo  Health check: http://localhost:8000/health
echo  Press Ctrl+C to stop.
echo.

python -m uvicorn main:app --host 0.0.0.0 --port 8000
pause
