#!/usr/bin/env bash
# ============================================================================
#  FedEx Streaming Platform - START ALL services + UIs (Linux/macOS).
#  Backend runs via Docker Compose; React UIs run as dev servers if present.
# ============================================================================
set -euo pipefail
cd "$(dirname "$0")"

echo "============================================================"
echo "   FedEx Streaming Platform - starting"
echo "============================================================"

# 1. Ensure .env exists
if [ ! -f .env ]; then
  echo "[i] .env not found - creating from .env.example. Edit secrets before real use."
  cp .env.example .env
fi

# 2. Docker checks
command -v docker >/dev/null 2>&1 || { echo "[X] Docker is not installed."; exit 1; }
docker info >/dev/null 2>&1 || { echo "[X] Docker engine is not running."; exit 1; }

# 3. Build + start backend services
echo "[i] Building images and starting backend services (postgres, producer, monitoring, etl)..."
docker compose up -d --build postgres producer-service monitoring-service etl-app

# 4. Start UIs if present
start_ui() {
  local dir="$1" port="$2"
  if [ ! -f "$dir/package.json" ]; then
    echo "[i] UI '$dir' not present yet - skipping."
    return
  fi
  [ -d "$dir/node_modules" ] || ( echo "[i] Installing '$dir' dependencies..."; cd "$dir" && npm install )
  echo "[i] Starting UI '$dir' on port $port ..."
  ( cd "$dir" && PORT="$port" nohup npm start >"../$dir-ui.log" 2>&1 & )
}
start_ui producer-ui 3001
start_ui ops-dashboard 3002

cat <<EOF

============================================================
   Platform is up
------------------------------------------------------------
   Postgres           localhost:5432
   ETL health         http://localhost:8081/health
   ETL metrics        http://localhost:9090/metrics
   Producer API       http://localhost:8095/api/producer
   Producer metrics   http://localhost:8095/actuator/prometheus
   Monitoring API     http://localhost:8096/api/monitor/metrics
   Producer UI        http://localhost:3001
   Ops Dashboard      http://localhost:3002
------------------------------------------------------------
   Publish 100 test events:
     curl -X POST "http://localhost:8095/api/producer/publish?count=100"
   Logs:  docker compose logs -f
   Stop:  ./stop-all.sh
============================================================
EOF
