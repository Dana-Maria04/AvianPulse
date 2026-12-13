"""Automated tests for user profile synchronization and veterinarian discovery."""

import requests


def test_sync_and_get_breeder_profile(api_url, breeder_headers):
    """POST /api/users/sync and GET /api/users/me must return the synced breeder profile."""
    sync_resp = requests.post(f"{api_url}/api/users/sync", headers=breeder_headers, timeout=10)
    assert sync_resp.status_code == 200
    profile = sync_resp.json()
    assert profile["username"] == "breeder1"
    assert profile["role"] == "BREEDER"

    me_resp = requests.get(f"{api_url}/api/users/me", headers=breeder_headers, timeout=10)
    assert me_resp.status_code == 200
    assert me_resp.json()["id"] == profile["id"]


def test_sync_vet_and_list_vets_as_breeder(api_url, breeder_headers, synced_vet):
    """GET /api/users/vets must list registered veterinarians for authenticated breeders."""
    resp = requests.get(f"{api_url}/api/users/vets", headers=breeder_headers, timeout=10)
    assert resp.status_code == 200
    vets = resp.json()
    vet_ids = [v["id"] for v in vets]
    assert synced_vet["id"] in vet_ids
    assert all(v["role"] == "VETERINARIAN" for v in vets)
