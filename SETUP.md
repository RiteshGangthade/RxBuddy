# RXBuddy V2 — Setup & Run Guide

## Prerequisites

| Tool | Version | Check |
|------|---------|-------|
| JDK | 17 | `java -version` |
| Maven | 3.8+ | `mvn -version` |
| Docker Desktop | Latest | `docker --version` |
| Node.js | 20+ | `node -v` |
| npm | 9+ | `npm -v` |

---

## 1. Start Infrastructure

```bash
# Start PostgreSQL, Redis, Kafka, MinIO
docker-compose up -d postgres redis kafka minio

# Verify all services are healthy (~30 sec for Kafka)
docker-compose ps
```

### Service Ports

| Service | Port | Purpose |
|---------|------|---------|
| PostgreSQL | 5432 | Database |
| Redis | 6379 | Cache |
| Kafka | 29092 | Event streaming |
| MinIO API | 9000 | Object storage |
| MinIO Console | 9001 | Storage UI |

---

## 2. Start Backend

```bash
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home mvn spring-boot:run
```

Wait for: `Started RxBuddyApplication in X seconds`

Flyway auto-runs database migrations and seed data on first start.

- **API Base URL:** http://localhost:8080/api
- **Swagger UI:** http://localhost:8080/api/swagger-ui.html
- **Health Check:** http://localhost:8080/api/actuator/health

---

## 3. Start Frontend

```bash
cd frontend
npm install
npm run dev
```

- **Frontend URL:** http://localhost:5173

---

## 4. (Optional) Start Monitoring

```bash
# Prometheus + Grafana
make up-monitoring
```

| Service | URL | Credentials |
|---------|-----|-------------|
| Prometheus | http://localhost:9090 | — |
| Grafana | http://localhost:3001 | admin / admin |

---

## 5. (Optional) Enable AI Features

Get a free Gemini API key from https://aistudio.google.com/apikey (no billing required).

```bash
AI_ENABLED=true \
GEMINI_API_KEY=your-gemini-api-key \
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home \
mvn spring-boot:run
```

### AI Endpoints
- **Smart Search:** `GET /api/v1/ai/search?q=fever medicine`
- **Dashboard Insights:** `GET /api/v1/ai/insights` (auto-fetches data, no manual input)

---

## 6. (Optional) Dev Tools

```bash
make up-dev        # Start pgAdmin
make up-all        # Start everything (pgAdmin + monitoring)
```

| Tool | URL | Credentials |
|------|-----|-------------|
| pgAdmin | http://localhost:8081 | admin@rxbuddy.com / admin |
| MinIO Console | http://localhost:9001 | rxbuddyminio / rxbuddyminio123 |

---

## Login Credentials

### Super Admin (Platform Owner)

Pre-seeded in database. Has access to all `/v1/admin/*` endpoints.

```
POST http://localhost:8080/api/v1/auth/login

{
  "phone": "9999999999",
  "password": "Admin@123"
}
```

### Pharmacy Owner (Create via Signup)

No pharmacy tenant exists by default — create one:

```
POST http://localhost:8080/api/v1/auth/signup

{
  "name": "My Pharmacy",
  "phone": "8483933500",
  "password": "Test@123",
  "storeName": "My Medical Store",
  "planCode": "PRO"
}
```

This creates: Tenant + Store + Subscription (30-day trial) + ADMIN role.

Login afterward:

```
POST http://localhost:8080/api/v1/auth/login

{
  "phone": "8483933500",
  "password": "Test@123"
}
```

### Auth Response

Both endpoints return:

```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbG...",
    "refreshToken": "eyJhbG...",
    "tokenType": "Bearer",
    "expiresIn": 900000,
    "user": {
      "id": 1,
      "name": "...",
      "role": "ADMIN",
      "tenantId": 1,
      "storeId": 1
    }
  }
}
```

Use `Authorization: Bearer <accessToken>` header for all subsequent API calls.

---

## Available Plans

| Plan | Monthly | Users | Products | Stores | Key Features |
|------|---------|-------|----------|--------|--------------|
| FREE | ₹0 | 2 | 100 | 1 | Billing, Inventory, Customers |
| BASIC | ₹499 | 3 | 500 | 1 | + Returns, Basic Reports |
| PRO | ₹999 | 10 | 2,000 | 3 | + Loyalty, Doctors, Advanced Reports |
| ENTERPRISE | ₹1,999 | 50 | 10,000 | 10 | + Multi-Store, White-Label |

---

## Quick Test Flow

```bash
# 1. Login as Super Admin
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"phone":"9999999999","password":"Admin@123"}'

# 2. Signup a pharmacy (copy the accessToken from response)
curl -s -X POST http://localhost:8080/api/v1/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"name":"Test Pharmacy","phone":"9876543210","password":"Test@123","storeName":"Main Store","planCode":"PRO"}'

# 3. Use the token for authenticated requests
TOKEN="paste-access-token-here"

# Platform dashboard (Super Admin token)
curl -s http://localhost:8080/api/v1/admin/dashboard \
  -H "Authorization: Bearer $TOKEN"

# Inventory report (Pharmacy Admin token)
curl -s http://localhost:8080/api/v1/reports/inventory \
  -H "Authorization: Bearer $TOKEN"

# AI Smart Search (if AI enabled)
curl -s "http://localhost:8080/api/v1/ai/search?q=fever%20medicine" \
  -H "Authorization: Bearer $TOKEN"
```

---

## Useful Make Commands

| Command | Description |
|---------|-------------|
| `make up` | Start core services |
| `make up-dev` | Start + pgAdmin |
| `make up-monitoring` | Start + Prometheus & Grafana |
| `make up-all` | Start everything |
| `make down` | Stop all services |
| `make clean` | Stop + remove volumes |
| `make logs-app` | View app logs |
| `make logs-kafka` | View Kafka logs |
| `make db-shell` | PostgreSQL CLI |
| `make redis-shell` | Redis CLI |
| `make test` | Run tests |

---

## Database Credentials

| Field | Value |
|-------|-------|
| Host | localhost |
| Port | 5432 |
| Database | rxbuddy |
| Username | rxbuddy |
| Password | rxbuddypassword |

---

## Troubleshooting

**Kafka takes too long to start?**
Wait 30-60 seconds. Check: `docker logs rxbuddy-kafka`

**Port already in use?**
Change ports in `.env` file or docker-compose environment variables.

**MinIO bucket not created?**
The app auto-creates the bucket on startup. Check MinIO console at http://localhost:9001.

**Tests failing?**
Run: `mvn test` — all 32 tests should pass with no external dependencies needed.

**Redis connection refused (local dev without Docker)?**
Set `spring.cache.type=none` in application-dev.yml to disable Redis caching during development.
