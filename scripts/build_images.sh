#!/usr/bin/env bash
# ==============================================================================
# Build Docker images for all custom AvianPulse microservices.
# Docker Swarm does not support `build:` in docker-stack.yml, so images are
# built explicitly before running `./scripts/deploy.sh`.
# ==============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"

cd "${ROOT_DIR}"

echo "Building custom image: avianpulse-api:latest..."
docker build -t avianpulse-api:latest ./services/api

echo "All custom images built successfully."
