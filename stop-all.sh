#!/usr/bin/env bash
# ============================================================================
#  FedEx Streaming Platform - STOP ALL services + UIs (Linux/macOS).
#    ./stop-all.sh        stop containers + UI dev servers (keeps data)
#    ./stop-all.sh -v     also delete the database volume
# ============================================================================
set -uo pipefail
cd "$(dirname "$0")"

echo "[i] Stopping backend services..."
docker compose down "${1:-}"

echo "[i] Stopping UI dev servers..."
pkill -f "producer-ui" 2>/dev/null || true
pkill -f "ops-dashboard" 2>/dev/null || true

echo "[OK] All services stopped."
