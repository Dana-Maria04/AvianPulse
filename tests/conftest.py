"""Shared pytest fixtures for AvianPulse end-to-end API tests."""

import os
import pytest
import requests

API_BASE_URL = os.getenv("API_BASE_URL", "http://127.0.0.1:8000")
KEYCLOAK_URL = os.getenv("KEYCLOAK_URL", "http://127.0.0.1:8080")
KEYCLOAK_REALM = os.getenv("KEYCLOAK_REALM", "avianpulse-realm")
KEYCLOAK_CLIENT_ID = os.getenv("KEYCLOAK_CLIENT_ID", "avianpulse-client")


def fetch_access_token(username: str, password: str) -> str:
    """Obtain a real RS256 JWT access token from Keycloak using Direct Access Grants."""
    token_url = f"{KEYCLOAK_URL}/realms/{KEYCLOAK_REALM}/protocol/openid-connect/token"
    response = requests.post(
        token_url,
        data={
            "client_id": KEYCLOAK_CLIENT_ID,
            "grant_type": "password",
            "username": username,
            "password": password,
        },
        timeout=10,
    )
    assert response.status_code == 200, f"Keycloak login failed for {username}: {response.text}"
    return response.json()["access_token"]


@pytest.fixture(scope="session")
def api_url() -> str:
    return API_BASE_URL


@pytest.fixture(scope="session")
def breeder_headers() -> dict:
    token = fetch_access_token("breeder1", "breeder123")
    return {"Authorization": f"Bearer {token}"}


@pytest.fixture(scope="session")
def vet_headers() -> dict:
    token = fetch_access_token("vet1", "vet123")
    return {"Authorization": f"Bearer {token}"}


@pytest.fixture(scope="session")
def synced_vet(api_url: str, vet_headers: dict) -> dict:
    """Ensure the demo veterinarian profile exists in PostgreSQL before consultation tests."""
    resp = requests.post(f"{api_url}/api/users/sync", headers=vet_headers, timeout=10)
    assert resp.status_code == 200, f"Vet sync failed: {resp.text}"
    return resp.json()


@pytest.fixture(scope="session")
def synced_breeder(api_url: str, breeder_headers: dict) -> dict:
    """Ensure the demo breeder profile exists in PostgreSQL."""
    resp = requests.post(f"{api_url}/api/users/sync", headers=breeder_headers, timeout=10)
    assert resp.status_code == 200, f"Breeder sync failed: {resp.text}"
    return resp.json()
