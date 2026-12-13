# AvianPulse: Distributed IoT Avian Telemedicine Platform

**Course:** Concurrent and Distributed Systems (SCD)
**Student:** Dana-Maria Caruntu, Group `342C3`

<p align="center">
  <img src="docs/AvianPulse_Gif.gif" alt="AvianPulse Intro Demo" width="720" />
</p>

---

## 1. Project Purpose

Birds instinctively mask clinical symptoms until illnesses reach critical stages, while specialized avian veterinarians are scarce and stressful clinic transport can worsen a bird's condition.

**AvianPulse** is a headless distributed backend designed for avian veterinary Health Tech. It combines **continuous IoT telemetry** (smart bird leg rings and cage environment sensors) with **veterinary telemedicine** (both remote `VIDEO` consultations and `IN_CLINIC` appointments), enabling early anomaly detection and informed clinical care.

---

## 2. What It Does

The platform operates without a dedicated frontend (API-first backend) and supports three actors:

* **Breeder / Bird Owner (`breeder`):**
  * Authenticates via Single Sign-On (Keycloak) and automatically synchronizes their profile in PostgreSQL.
  * Registers, updates, and deactivates IoT devices: **bird leg rings** (`BIRD_RING`: heart rate, activity, peripheral temperature) and **cage sensors** (`CAGE_SENSOR`: ambient temperature, humidity, noise level).
  * Discovers available avian veterinarians and books `VIDEO` (with an auto-generated meeting link) or `IN_CLINIC` consultations, optionally attaching a bird's sensor.
* **Avian Veterinarian (`veterinarian`):**
  * Authenticates via SSO and views appointments assigned specifically to them.
  * Accesses active sensors strictly for breeders who booked consultations with them, correlating telemetry with clinical signs.
  * Finalizes consultations by recording `clinicalNotes` and `diagnosis` (`PENDING` -> `COMPLETED`).
* **IoT Telemetry Pipeline *(Planned for Milestone 3)*:**
  * Concurrent virtual sensors (`iot-simulator`) publish telemetry asynchronously to RabbitMQ.
  * Multiple replicated `ingestion-worker` instances consume messages in parallel (Competing Consumers), enforce distributed per-sensor rate-limiting in Redis (`60 packets/min`), store time-series metrics in InfluxDB, and emit deduplicated health alerts.

---

## 3. Technology Stack & How It Works

AvianPulse uses a **polyglot microservices architecture** orchestrated in **Docker Swarm**:

| Component | Technology | Role & How It Works | Status |
| :--- | :--- | :--- | :---: |
| **`api-service`** *(Custom)* | Java 21, Spring Boot 3, Spring Data JPA (Hibernate), Spring Security OAuth2 Resource Server, Springdoc OpenAPI | Layered REST API (`Controller -> Service -> Repository -> Entity`). Verifies Keycloak JWT RS256 signatures via JWKS (stateless), enforces role-based access (`@PreAuthorize`), and persists data to PostgreSQL via Hibernate ORM. | **M2** |
| **`keycloak`** *(Open-Source)* | Keycloak 25 | Central Identity Provider (SSO / OAuth2 / OIDC). Auto-imports `infra/keycloak/realm-export.json` on startup with realm `avianpulse-realm`, client `avianpulse-client`, roles, and demo users. | **M2** |
| **`postgres`** *(Open-Source)* | PostgreSQL 15 | Relational database hosting both `avianpulse` (app data) and `keycloak` (IAM data), auto-initialized via `infra/postgres/init.sql` and persisted in named volume `postgres_data`. Internal only (no host port). | **M2** |
| **`influxdb`** *(Open-Source)* | InfluxDB 2.7 | Time-series database auto-configured at boot (`telemetry` bucket) for high-frequency IoT sensor readings (`influxdb_data` volume). | **M2** |
| **`rabbitmq`** *(Open-Source)* | RabbitMQ 3 (Management) | Message broker decoupling IoT producers from workers via `telemetry_queue` (`rabbitmq_data` volume). | **M2** |
| **`redis`** *(Open-Source)* | Redis (Alpine, password-protected) | In-memory store isolated on `cache_net` for atomic distributed rate-limiting (`INCR`/`EXPIRE`) and alert deduplication (`SET NX EX`). Internal only. | **M2** |
| **`ingestion-worker`** *(Custom)* | Python (`pika`, `redis`, `influxdb-client`) | Replicated (`x3`) worker service consuming from RabbitMQ with manual `ack` and writing metrics to InfluxDB. | **M3** |
| **`iot-simulator`** *(Custom)* | Python (`asyncio`, `pika`) | Simulates concurrent bird rings, cage sensors, anomalies, and faulty flood sensors. | **M3** |

### Network Segmentation (Least-Privilege Overlay Networks)

All inter-service communication uses internal Docker DNS names injected via environment variables (`.env`, zero hardcoded addresses) across **5 isolated overlay networks**:

| Overlay Network | Connected Services | Isolation Guarantee |
| :--- | :--- | :--- |
| `auth_net` | `keycloak`, `api-service` | Only `api-service` fetches Keycloak's public signing keys (JWKS). |
| `db_net` | `postgres`, `keycloak`, `api-service` | PostgreSQL is completely unreachable from the host and from IoT services. |
| `tsdb_net` | `influxdb`, `api-service`, `ingestion-worker` *(M3)* | `iot-simulator` cannot write directly to InfluxDB. |
| `broker_net` | `rabbitmq`, `iot-simulator` *(M3)*, `ingestion-worker` *(M3)* | `iot-simulator` can communicate strictly with RabbitMQ. |
| `cache_net` | `redis`, `ingestion-worker` *(M3)* | Redis is completely internal and accessible only to worker replicas. |

---

## 4. Diagrams

### System Architecture
![AvianPulse Architecture Diagram](docs/AvianPulse_Architecture_Diagram.png)

### Relational Database Schema (PostgreSQL / Hibernate ORM)
![AvianPulse Database ER Diagram](docs/AvianPulse_Database_Diagram.png)

* **`users`**: Primary key `id` matches the Keycloak JWT `sub` UUID; stores `username`, `email`, `full_name`, `role` (`BREEDER` | `VETERINARIAN`), and `created_at`.
* **`sensors`**: Auto-generated UUID `id`, foreign key `owner_id -> users.id`, `category` (`BIRD_RING` | `CAGE_SENSOR`), `metric_type`, `target_label`, and `active` flag (soft delete preserves history and consultation links).
* **`consultations`**: Links `breeder_id -> users.id`, `vet_id -> users.id`, and optional `sensor_id -> sensors.id`; stores `scheduled_at`, `type` (`VIDEO` | `IN_CLINIC`), `status` (`PENDING` | `COMPLETED`), nullable `video_link`, `clinical_notes`, and `diagnosis`.

---

## 5. Setup & Deployment (Docker Swarm)

### Prerequisites
* Docker Engine (with Docker Swarm)
* Python 3 with `pytest` and `requests` (only required for running the automated test suite)

### Step 1: Build custom images & deploy the stack
```bash
./scripts/build_images.sh
./scripts/deploy.sh
```
*What happens automatically:*
1. `build_images.sh` runs a multi-stage Docker build (Maven + JDK 21 -> lightweight Temurin 21 JRE Alpine) for `avianpulse-api:latest`.
2. `deploy.sh` creates `.env` from `.env.example` if missing, exports environment variables for Swarm substitution, initializes Docker Swarm if inactive, and deploys `docker-stack.yml`.
3. PostgreSQL creates both databases (`avianpulse` and `keycloak`), Keycloak auto-imports `avianpulse-realm`, and Hibernate automatically creates the JPA tables.

### Step 2: Verify all services are running (`1/1`)
```bash
docker stack services avianpulse
```

### Exposed Interfaces & Demo Accounts
| Service | URL | Credentials |
| :--- | :--- | :--- |
| **Swagger UI (API)** | `http://127.0.0.1:8000/swagger-ui.html` | Use JWT Bearer token from demo accounts below |
| **Keycloak Admin** | `http://127.0.0.1:8080/admin` | `admin` / `admin` (realm: `avianpulse-realm`) |
| **RabbitMQ UI** | `http://127.0.0.1:15672` | `avianpulse` / `avianpulse_rabbit` |
| **InfluxDB UI** | `http://127.0.0.1:8086` | `admin` / `avianpulse_influx` |

**Pre-configured Keycloak Demo Users:**
* **Breeder:** `breeder1` / `breeder123` (role: `breeder`)
* **Veterinarian:** `vet1` / `vet123` (role: `veterinarian`)

*(Tip for Linux + Docker Swarm: use `127.0.0.1` instead of `localhost` to avoid IPv6 `::1` routing delays on the Swarm ingress mesh.)*

### Optional: Inspect PostgreSQL tables directly
```bash
docker exec -it $(docker ps -q -f name=avianpulse_postgres) psql -U avianpulse -d avianpulse -c "\dt"
```

### Stop the stack (data persists in Docker volumes)
```bash
docker stack rm avianpulse
```

---

## 6. REST API Endpoints (Milestone 2)

Every `/api/**` endpoint requires a valid Keycloak `Authorization: Bearer <JWT>` header:

| Method | Endpoint | Allowed Role | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/users/sync` | Any authenticated | Synchronize Keycloak JWT identity into PostgreSQL (`200`) |
| `GET` | `/api/users/me` | Any authenticated | Retrieve current user profile (`200`) |
| `GET` | `/api/users/vets` | `breeder` | List registered avian veterinarians (`200`) |
| `POST` | `/api/sensors` | `breeder` | Register a `BIRD_RING` or `CAGE_SENSOR` (`201`) |
| `GET` | `/api/sensors` | Any authenticated | Own active sensors (`breeder`) or assigned patients' sensors (`veterinarian`) (`200`) |
| `PUT` | `/api/sensors/{id}` | `breeder` (owner) | Update sensor configuration (`200`) |
| `DELETE` | `/api/sensors/{id}` | `breeder` (owner) | Soft-deactivate sensor (`active = false`) (`200`) |
| `POST` | `/api/consultations` | `breeder` | Book a `VIDEO` or `IN_CLINIC` appointment (`201`) |
| `GET` | `/api/consultations` | Any authenticated | List consultations filtered by role (`200`) |
| `PUT` | `/api/consultations/{id}` | `veterinarian` (assigned) | Save `clinicalNotes` & `diagnosis`, set `COMPLETED` (`200`) |

*(Route 11, `GET /api/sensors/{id}/readings`, will be connected to InfluxDB in Milestone 3 alongside `ingestion-worker` and `iot-simulator`.)*

---

## 7. Testing & Verification

### Option A: Automated Test Suite (`pytest`, organized by feature)
Tests are structured in separate folders per functionality under `tests/`:
* `tests/auth/test_auth.py`: Unauthenticated `401`, invalid JWT `401`, public OpenAPI, RBAC `403`.
* `tests/users/test_users.py`: Profile sync, `/me`, veterinarian listing.
* `tests/sensors/test_sensors.py`: Full CRUD (`POST` -> `GET` -> `PUT` -> `DELETE`), Bean Validation `400`, nonexistent `404`.
* `tests/consultations/test_consultations.py`: `VIDEO` (with link) & `IN_CLINIC` (`videoLink = null`), patient sensor visibility for assigned vet, completion rules (`403` for breeder, `200` for assigned vet), `400` when booking a non-vet.

Run all 12 automated tests in one command:
```bash
./scripts/run_tests.sh
```

### Option B: Interactive Verification via Swagger UI
1. Obtain a JWT access token from Keycloak (for `breeder1` or `vet1`):
   ```bash
   curl -s -X POST "http://127.0.0.1:8080/realms/avianpulse-realm/protocol/openid-connect/token" \
     -d "client_id=avianpulse-client" \
     -d "grant_type=password" \
     -d "username=breeder1" \
     -d "password=breeder123" | python3 -c "import sys, json; print(json.load(sys.stdin)['access_token'])"
   ```
2. Open **`http://127.0.0.1:8000/swagger-ui.html`**.
3. Click **Authorize** (top right), paste the raw `eyJ...` token (without quotes), and click **Authorize** -> **Close**.
4. Expand any endpoint (e.g., `POST /api/users/sync`, `POST /api/sensors`, `POST /api/consultations`), click **Try it out** -> **Execute**, and inspect the live HTTP status code and JSON response.

### Option C: Verification via Postman
1. Open Postman and click **Import**.
2. Select [`tests/postman/AvianPulse.postman_collection.json`](tests/postman/AvianPulse.postman_collection.json).
3. Click **Run collection** on **AvianPulse REST API (Milestone 2)** (keep requests in order):
   * Requests `1. Auth` automatically fetch and store `BREEDER_TOKEN` and `VET_TOKEN` as collection variables.
   * Subsequent folders (`2. Users`, `3. Sensors`, `4. Consultations`) execute all endpoints and validate status codes and response payloads automatically.
