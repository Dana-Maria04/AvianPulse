"""Automated tests for SSO / JWT authentication and role-based access control."""

import requests


def test_missing_token_returns_401(api_url):
    """Protected endpoints must reject unauthenticated requests with 401."""
    resp = requests.get(f"{api_url}/api/users/me", timeout=10)
    assert resp.status_code == 401


def test_invalid_token_returns_401(api_url):
    """Malformed or forged JWTs must be rejected by Spring Security RS256 verification."""
    headers = {"Authorization": "Bearer this.is.not.a.valid.jwt"}
    resp = requests.get(f"{api_url}/api/users/me", headers=headers, timeout=10)
    assert resp.status_code == 401


def test_swagger_ui_is_public(api_url):
    """OpenAPI specification endpoint must be reachable without a token."""
    resp = requests.get(f"{api_url}/v3/api-docs", timeout=10)
    assert resp.status_code == 200
    assert "openapi" in resp.json()


def test_vet_cannot_access_breeder_only_routes(api_url, vet_headers):
    """RBAC must block veterinarians from breeder-only endpoints with 403 Forbidden."""
    resp_vets = requests.get(f"{api_url}/api/users/vets", headers=vet_headers, timeout=10)
    assert resp_vets.status_code == 403

    resp_sensor = requests.post(
        f"{api_url}/api/sensors",
        headers=vet_headers,
        json={"category": "BIRD_RING", "metricType": "heart_rate", "targetLabel": "Unauthorized-Bird"},
        timeout=10,
    )
    assert resp_sensor.status_code == 403
