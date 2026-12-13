"""Automated CRUD and validation tests for avian IoT sensors."""

import uuid
import requests


def test_sensor_full_crud_lifecycle(api_url, breeder_headers, synced_breeder):
    """Verify POST (201) -> GET (200) -> PUT (200) -> DELETE soft-delete (200)."""
    # 1. Create sensor
    create_resp = requests.post(
        f"{api_url}/api/sensors",
        headers=breeder_headers,
        json={
            "category": "BIRD_RING",
            "metricType": "heart_rate",
            "targetLabel": "Test-Parrot-01",
        },
        timeout=10,
    )
    assert create_resp.status_code == 201
    created = create_resp.json()
    sensor_id = created["id"]
    assert created["ownerId"] == synced_breeder["id"]
    assert created["category"] == "BIRD_RING"
    assert created["active"] is True

    # 2. List sensors contains the newly registered sensor
    list_resp = requests.get(f"{api_url}/api/sensors", headers=breeder_headers, timeout=10)
    assert list_resp.status_code == 200
    assert any(s["id"] == sensor_id for s in list_resp.json())

    # 3. Update sensor configuration
    update_resp = requests.put(
        f"{api_url}/api/sensors/{sensor_id}",
        headers=breeder_headers,
        json={
            "category": "CAGE_SENSOR",
            "metricType": "ambient_temp",
            "targetLabel": "Test-Cage-A1",
        },
        timeout=10,
    )
    assert update_resp.status_code == 200
    updated = update_resp.json()
    assert updated["category"] == "CAGE_SENSOR"
    assert updated["targetLabel"] == "Test-Cage-A1"

    # 4. Soft-delete sensor
    del_resp = requests.delete(f"{api_url}/api/sensors/{sensor_id}", headers=breeder_headers, timeout=10)
    assert del_resp.status_code == 200
    assert del_resp.json()["active"] is False

    # 5. Deactivated sensor no longer appears in active list
    list_after = requests.get(f"{api_url}/api/sensors", headers=breeder_headers, timeout=10)
    assert list_after.status_code == 200
    assert all(s["id"] != sensor_id for s in list_after.json())


def test_sensor_validation_rejects_blank_fields(api_url, breeder_headers):
    """Blank required fields must fail Bean Validation with 400 Bad Request."""
    resp = requests.post(
        f"{api_url}/api/sensors",
        headers=breeder_headers,
        json={"category": "BIRD_RING", "metricType": "heart_rate", "targetLabel": ""},
        timeout=10,
    )
    assert resp.status_code == 400


def test_sensor_update_nonexistent_returns_404(api_url, breeder_headers):
    """Updating an unknown sensor UUID must return 404 Not Found."""
    fake_id = str(uuid.uuid4())
    resp = requests.put(
        f"{api_url}/api/sensors/{fake_id}",
        headers=breeder_headers,
        json={"category": "BIRD_RING", "metricType": "activity", "targetLabel": "Ghost"},
        timeout=10,
    )
    assert resp.status_code == 404
