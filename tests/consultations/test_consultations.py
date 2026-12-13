"""Automated workflow tests for VIDEO and IN_CLINIC veterinary consultations."""

import requests


def test_video_consultation_end_to_end_workflow(
    api_url, breeder_headers, vet_headers, synced_breeder, synced_vet
):
    """Breeder registers sensor -> books VIDEO consultation -> vet sees sensor & completes consultation."""
    # 1. Breeder registers an active sensor for the bird
    sensor_resp = requests.post(
        f"{api_url}/api/sensors",
        headers=breeder_headers,
        json={
            "category": "BIRD_RING",
            "metricType": "heart_rate",
            "targetLabel": "Consultation-Bird-01",
        },
        timeout=10,
    )
    assert sensor_resp.status_code == 201
    sensor_id = sensor_resp.json()["id"]

    # 2. Breeder books a VIDEO consultation with vet1
    book_resp = requests.post(
        f"{api_url}/api/consultations",
        headers=breeder_headers,
        json={
            "vetId": synced_vet["id"],
            "sensorId": sensor_id,
            "scheduledAt": "2026-12-20T14:00:00Z",
            "type": "VIDEO",
        },
        timeout=10,
    )
    assert book_resp.status_code == 201
    booking = book_resp.json()
    consultation_id = booking["id"]
    assert booking["status"] == "PENDING"
    assert booking["type"] == "VIDEO"
    assert booking["videoLink"] is not None and booking["videoLink"].startswith("https://")
    assert booking["sensorId"] == sensor_id

    # 3. Both breeder and vet see the appointment in GET /api/consultations
    breeder_list = requests.get(f"{api_url}/api/consultations", headers=breeder_headers, timeout=10)
    vet_list = requests.get(f"{api_url}/api/consultations", headers=vet_headers, timeout=10)
    assert breeder_list.status_code == 200
    assert vet_list.status_code == 200
    assert any(c["id"] == consultation_id for c in breeder_list.json())
    assert any(c["id"] == consultation_id for c in vet_list.json())

    # 4. Assigned vet can now inspect the patient's sensor via GET /api/sensors
    vet_sensors = requests.get(f"{api_url}/api/sensors", headers=vet_headers, timeout=10)
    assert vet_sensors.status_code == 200
    assert any(s["id"] == sensor_id for s in vet_sensors.json())

    # 5. Breeder is forbidden from completing the consultation (vet only)
    forbid_resp = requests.put(
        f"{api_url}/api/consultations/{consultation_id}",
        headers=breeder_headers,
        json={"clinicalNotes": "Self note", "diagnosis": "Healthy"},
        timeout=10,
    )
    assert forbid_resp.status_code == 403

    # 6. Assigned vet completes the consultation with clinical notes and diagnosis
    complete_resp = requests.put(
        f"{api_url}/api/consultations/{consultation_id}",
        headers=vet_headers,
        json={
            "clinicalNotes": "Normal heart rate and strong vocal activity.",
            "diagnosis": "Healthy avian patient, routine follow-up in 6 months.",
        },
        timeout=10,
    )
    assert complete_resp.status_code == 200
    completed = complete_resp.json()
    assert completed["status"] == "COMPLETED"
    assert "Normal heart rate" in completed["clinicalNotes"]
    assert "Healthy avian patient" in completed["diagnosis"]

    # Cleanup: deactivate the test sensor
    requests.delete(f"{api_url}/api/sensors/{sensor_id}", headers=breeder_headers, timeout=10)


def test_in_clinic_consultation_has_no_video_link(api_url, breeder_headers, synced_vet):
    """IN_CLINIC consultations must not generate a video link and allow omitting sensorId."""
    resp = requests.post(
        f"{api_url}/api/consultations",
        headers=breeder_headers,
        json={
            "vetId": synced_vet["id"],
            "scheduledAt": "2026-12-22T10:30:00Z",
            "type": "IN_CLINIC",
        },
        timeout=10,
    )
    assert resp.status_code == 201
    body = resp.json()
    assert body["type"] == "IN_CLINIC"
    assert body["status"] == "PENDING"
    assert body["videoLink"] is None
    assert body["sensorId"] is None


def test_booking_with_non_vet_user_returns_400(api_url, breeder_headers, synced_breeder):
    """Attempting to book a consultation with a breeder instead of a vet must return 400."""
    resp = requests.post(
        f"{api_url}/api/consultations",
        headers=breeder_headers,
        json={
            "vetId": synced_breeder["id"],
            "scheduledAt": "2026-12-23T09:00:00Z",
        },
        timeout=10,
    )
    assert resp.status_code == 400
