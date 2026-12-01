#!/usr/bin/env bash
# ==============================================================================
# Deploy (or update) the AvianPulse stack in Docker Swarm.
# Ensures `.env` exists, exports its variables (since `docker stack deploy`
# does not auto-load `.env`), initializes Swarm if needed, and deploys.
# ==============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
STACK_NAME="avianpulse"

cd "${ROOT_DIR}"

# Auto-create `.env` from `.env.example` for out-of-the-box execution (Rule 3.1.4)
if [ ! -f ".env" ]; then
    echo "No .env found — creating one from .env.example..."
    cp .env.example .env
fi

# Export all variables from `.env` into the current shell for Swarm substitution
set -a
source .env
set +a

# Initialize Docker Swarm if not already active on this host
SWARM_STATE="$(docker info --format '{{.Swarm.LocalNodeState}}')"
if [ "${SWARM_STATE}" != "active" ]; then
    echo "Initializing Docker Swarm..."
    docker swarm init
fi

echo "Deploying stack '${STACK_NAME}' from docker-stack.yml..."
docker stack deploy -c docker-stack.yml "${STACK_NAME}"

echo ""
echo "Current services status:"
docker stack services "${STACK_NAME}"
