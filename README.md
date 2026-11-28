# PS030 – VoyageCraft Multi-Destination Travel Package & Reservation Platform

Team PS30-S25-11 · 24SDCS03R SOA Programming and Microservices

Spring Boot 3.5.6 · Spring Cloud 2025.0.0 · Java 17+ · H2 (MySQL in Docker)

## Architecture

```
Browser (http://localhost:8080 traveler portal)
   │  JWT in Authorization header
   ▼
API Gateway :8080 ── JWT check, strips spoofed headers, blocks /internal/, lb:// routing
   │  (looks up services in Eureka :8761, round-robin load balancing)
   ├── /auth/**          → Auth Service    :8085  register / login, issues JWT
   ├── /api/packages/**  → Package Service :8081 + :8091 (2 replicas, shared DB)
   ├── /api/bookings/**  → Booking Service :8082
   └── /api/payments/**  → Payment Service :8083

Booking flow (OpenFeign + LoadBalancer):
  Booking ─1─► Package (check seats) ─2─► Payment (charge) ─3─► Package (reserve seats, row-locked)
  If step 3 fails (sold out while paying) → payment is refunded automatically.
Real-time updates: Server-Sent Events  /api/packages/stream (seats)  /api/bookings/stream (booking status)
```

| Requirement | Where |
|---|---|
| JWT authentication | `auth-service` (`JwtService`), `api-gateway` (`JwtAuthenticationFilter`) |
| Package Service manages packages | `package-service` – CRUD (admin), search, capacity |
| Prevent overbooking | `PESSIMISTIC_WRITE` lock + `@Version` in `TravelPackageRepository` / `TravelPackage`; `ConcurrentReservationIntegrationTest` (30 threads, 10 seats) |
| Booking Service handles reservations | `booking-service` – `BookingService` orchestration, cancel |
| Payment Service processes transactions | `payment-service` – process, refund, card masking |
| Booking → Payment → Package update | `BookingService.create()` via Feign `PaymentClient`, `PackageClient` |
| Eureka registration | `eureka-server`, every service is a Eureka client |
| API Gateway routing | `api-gateway/src/main/resources/application.yml` |
| Load balancing | `lb://` routes + Feign/Spring Cloud LoadBalancer, 2 package-service replicas, `/api/packages/instance` |
| Real-time updates | SSE publishers in package and booking services, live feed in portal |
| Unit & integration tests | 55 tests: `mvn clean install` |
| Deploy | `start-all.ps1` (local), `Dockerfile` + `docker-compose.yml` |

Demo accounts: `traveler / traveler123`, `admin / admin123`.
Payment simulation: card ending in `0000` is declined; amounts above 50,000 are declined.

## Build & test

```
mvn clean install
```

## Deploy (Windows, one command)

```
powershell -ExecutionPolicy Bypass -File .\deploy.ps1
```
Stops any running copy, builds and tests every module, packages the runnable jars into `deploy\`
(eureka-server, auth, payment, package x2, booking, api-gateway) and starts the platform from there.
Logs go to `deploy\logs\`. Add `-SkipTests` for a faster redeploy. Stop with `.\stop-all.ps1`.

## Swagger UI (CRUD with JWT)

| Swagger UI | Use it for |
|---|---|
| http://localhost:8085/swagger-ui.html | Auth Service: `POST /auth/login` (`admin / admin123`) → copy `token` |
| http://localhost:8081/swagger-ui.html | Package Service: **Authorize** (paste token) → POST create, GET read, PUT update, DELETE |

Requests go through the API Gateway (server `http://localhost:8080`), so the JWT is checked there.

## Run in GitHub Codespaces

On GitHub: **Code → Codespaces → Create codespace on main**. The container (Java 17, Maven, Node) builds every
service and starts all 7 with `start-all.sh`; port **8080** (portal) opens in the browser, **8761** is Eureka
(PORTS tab). In the terminal: `bash start-all.sh test` runs the Postman CRUD collection, `bash start-all.sh stop`
stops everything.

## Postman (CRUD)

`postman/VoyageCraft-CRUD.postman_collection.json`: login (JWT) → create → read all → read one → update →
delete → read deleted (404) → create without JWT (401), each with tests. Import it into Postman and click
**Run**. Postman on the web needs the **Desktop Agent** to reach `localhost`. Latest results: `postman/CRUD-results.md`.

## CI/CD on GitHub

`.github/workflows/ci-cd.yml` runs on every push: it builds all 6 services with JDK 17 and runs every
unit and integration test (see the **Actions** tab). Pushing a tag `v*` also publishes a **Release** with
the runnable jars.

## Monitoring

| What | Where |
|---|---|
| Service registry (which instances are UP) | http://localhost:8761 |
| Health of each service (Spring Actuator) | `http://localhost:<port>/actuator/health` |
| Gateway routes | http://localhost:8080/actuator/gateway/routes |
| Each service's own page | http://localhost:8081 (8082, 8083, 8085, 8091) |
| Load balancing | portal → "Run test" |
| Logs | `deploy\logs\` |

## Run locally (Windows)

```
powershell -ExecutionPolicy Bypass -File .\start-all.ps1 -Build
```
Then open http://localhost:8080 (portal) and http://localhost:8761 (Eureka). Stop with `.\stop-all.ps1`.

Manual start order if running from STS: eureka-server → auth-service, payment-service, package-service,
booking-service → api-gateway. For a second package-service instance, duplicate its run configuration and add
the VM argument `-Dserver.port=8091`.

## Run with Docker

```
docker compose up --build
```

## Import into Spring Tools (STS)

1. Open Spring Tools (`SpringToolsForEclipse.exe`) and pick any workspace folder.
2. **File → Import… → Maven → Existing Maven Projects → Next**.
3. Root Directory: this folder (`voyagecraft-travel-platform`) → **Select All** (root + 6 modules) → **Finish**.
4. Wait for the Maven download/build at the bottom right to finish.
5. In the **Boot Dashboard** (Window → Show View → Other → Spring → Boot Dashboard) start `eureka-server` first,
   then the other services, then `api-gateway`. Or right-click a project's `*Application.java` → Run As → Spring Boot App.
6. Run tests: right-click a project → Run As → JUnit Test (or Maven test).

## Key API calls (through the gateway)

```
POST /auth/register   {"username","password","fullName","email"}
POST /auth/login      {"username","password"}            → {token}
GET  /api/packages?destination=rome                       (public)
POST /api/packages    (ADMIN)                             create package
POST /api/bookings    {"packageId":1,"travelers":2,"paymentMethod":"CARD","cardNumber":"4111111111111111"}
GET  /api/bookings/my
POST /api/bookings/{id}/cancel                            releases seats + refunds
GET  /api/payments                                        own payments (admin: all)
GET  /api/packages/instance                               shows which replica answered
```
