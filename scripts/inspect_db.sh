#!/usr/bin/env bash
# ==============================================================================
# Inspect PostgreSQL tables and rows inside the isolated `avianpulse_postgres`
# container without exposing port 5432 to the host (Rule 3.1.9).
#
# Usage:
#   ./scripts/inspect_db.sh                         # Show tables + all rows
#   ./scripts/inspect_db.sh "SELECT * FROM users;"  # Run a custom SQL query
# ==============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"

cd "${ROOT_DIR}"

if [ -f ".env" ]; then
    set -a
    source .env
    set +a
fi

DB_USER="${POSTGRES_USER:-avianpulse}"
DB_NAME="${POSTGRES_DB:-avianpulse}"

CONTAINER_ID="$(docker ps -q -f name=avianpulse_postgres | head -n 1)"
if [ -z "${CONTAINER_ID}" ]; then
    echo "Error: avianpulse_postgres container is not running."
    exit 1
fi

run_sql() {
    docker exec "${CONTAINER_ID}" psql -U "${DB_USER}" -d "${DB_NAME}" -c "$1"
}

if [ $# -gt 0 ]; then
    run_sql "$1"
    exit 0
fi

echo "=== Tables created by Hibernate ORM ==="
run_sql "\dt"

echo "=== users ==="
run_sql "SELECT id, username, full_name, role FROM users ORDER BY created_at;"

echo "=== sensors ==="
run_sql "SELECT id, category, metric_type, target_label, active FROM sensors ORDER BY created_at;"

echo "=== consultations ==="
run_sql "SELECT id, type, status, video_link, diagnosis FROM consultations ORDER BY created_at;"
