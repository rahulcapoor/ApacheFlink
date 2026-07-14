@echo off
REM ===========================================================================
REM  FedEx Streaming Platform - STOP ALL services + UIs (Windows).
REM    stop-all.bat        stop containers + UI dev servers (keeps data)
REM    stop-all.bat -v     also delete the database volume
REM ===========================================================================
setlocal
cd /d "%~dp0"

echo [i] Stopping backend services...
docker compose down %1

echo [i] Stopping UI dev servers...
taskkill /FI "WINDOWTITLE eq producer-ui*" /T /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq ops-dashboard*" /T /F >nul 2>&1

echo [OK] All services stopped.
endlocal
