#!/usr/bin/env bash
# ==============================================================================
# Run all automated end-to-end tests grouped by functionality (Rule 3.1.10).
# Requires the AvianPulse Docker Swarm stack to be running (`./scripts/deploy.sh`).
# ==============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"

cd "${ROOT_DIR}"

export API_BASE_URL="${API_BASE_URL:-http://127.0.0.1:8000}"
export KEYCLOAK_URL="${KEYCLOAK_URL:-http://127.0.0.1:8080}"

echo "Running AvianPulse automated test suite against ${API_BASE_URL}..."
pytest -v tests/
