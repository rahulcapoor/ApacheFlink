@echo off
REM ===========================================================================
REM  FedEx Streaming Platform - START ALL services + UIs (Windows).
REM  Backend runs via Docker Compose; React UIs run as dev servers if present.
REM ===========================================================================
setlocal EnableDelayedExpansion
cd /d "%~dp0"

echo.
echo ============================================================
echo    FedEx Streaming Platform - starting
echo ============================================================

REM ---- 1. Ensure .env exists -------------------------------------------------
if not exist ".env" (
  echo [i] .env not found - creating from .env.example. Edit secrets before real use.
  copy /Y ".env.example" ".env" >nul
)

REM ---- 2. Docker checks ------------------------------------------------------
where docker >nul 2>&1
if errorlevel 1 goto :no_docker
docker info >nul 2>&1
if errorlevel 1 goto :no_engine

REM ---- 3. Build + start backend services -------------------------------------
echo [i] Building images and starting backend services (postgres, producer, monitoring, etl)...
docker compose up -d --build postgres producer-service monitoring-service etl-app
if errorlevel 1 goto :fail

REM ---- 4. Start UIs if present (skipped until the React apps are added) -------
call :start_ui "producer-ui" 3001
call :start_ui "ops-dashboard" 3002

echo.
echo ============================================================
echo    Platform is up
echo ------------------------------------------------------------
echo    Postgres           localhost:5432
echo    ETL health         http://localhost:8081/health
echo    ETL metrics        http://localhost:9090/metrics
echo    Producer API       http://localhost:8095/api/producer
echo    Producer metrics   http://localhost:8095/actuator/prometheus
echo    Monitoring API     http://localhost:8096/api/monitor/metrics
echo    Producer UI        http://localhost:3001
echo    Ops Dashboard      http://localhost:3002
echo ------------------------------------------------------------
echo    Publish 100 test events:
echo      curl -X POST "http://localhost:8095/api/producer/publish?count=100"
echo    Logs:  docker compose logs -f
echo    Stop:  stop-all.bat
echo ============================================================
echo.
goto :end

REM ---- Subroutine: start a React UI dev server -------------------------------
:start_ui
if not exist "%~1\package.json" (
  echo [i] UI '%~1' not present yet - skipping.
  goto :eof
)
if not exist "%~1\node_modules" (
  echo [i] Installing '%~1' dependencies (first run)...
  pushd "%~1" & call npm install & popd
)
echo [i] Starting UI '%~1' on port %~2 ...
start "%~1" cmd /c "cd /d %~dp0%~1 && set PORT=%~2&& npm start"
goto :eof

:no_docker
echo [X] Docker is not installed or not on PATH. Install Docker Desktop, then re-run.
goto :fail
:no_engine
echo [X] Docker Desktop is installed but the engine is not running. Start it, then re-run.
goto :fail
:fail
echo.
echo Startup failed.
endlocal
exit /b 1
:end
endlocal
exit /b 0
