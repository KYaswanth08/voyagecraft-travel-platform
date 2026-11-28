# VoyageCraft CRUD results

Run: 2026-11-29 01:58:23 against http://localhost:8080 (API Gateway, JWT). Same requests as `VoyageCraft-CRUD.postman_collection.json`.

| # | Request | Method | URL | Status | Expected | Result | ms |
|---|---|---|---|---|---|---|---|
| 0 | 0. Login as admin (get JWT) | POST | /auth/login | 200 | 200 | PASS | 150 |
| 1 | 1. CREATE package (POST) | POST | /api/packages | 201 | 201 | PASS | 1728 |
| 2 | 2. READ all packages (GET) | GET | /api/packages | 200 | 200 | PASS | 43 |
| 3 | 3. READ one package (GET by id) | GET | /api/packages/33 | 200 | 200 | PASS | 59 |
| 4 | 4. UPDATE package (PUT) | PUT | /api/packages/33 | 200 | 200 | PASS | 51 |
| 5 | 5. DELETE package (DELETE) | DELETE | /api/packages/33 | 204 | 204 | PASS | 565 |
| 6 | 6. READ deleted package (expect 404) | GET | /api/packages/33 | 404 | 404 | PASS | 63 |
| 7 | 7. CREATE without JWT (expect 401) | POST | /api/packages | 401 | 401 | PASS | 4 |

**8 of 8 passed.**

## Responses

### 0. Login as admin (get JWT)
POST http://localhost:8080/auth/login -> **200** (expected 200)
```json
{"token":"eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJhZG1pbiIsInJvbGUiOiJBRE1JTiIsImlzcyI6InZveWFnZWNyYWZ0LWF1dGgiLCJpYXQiOjE3OTU4OTc3MDAsImV4cCI6MTc5NTkwMTMwMH0.yD5KC5ZqfuB0_uKs0n03mpBGtPWvLi9xgCLJoOKubp6Y7X7CLZpilTfkktrFwRPi","tokenType":"Bearer","username":"admin","role":"ADMIN","expiresInMs":3600000}
```

### 1. CREATE package (POST)
POST http://localhost:8080/api/packages -> **201** (expected 201)
```json
{"id":33,"code":"PM-DEMO-1795897700501","name":"Kerala Backwaters","destinations":"Kochi, Alleppey, Munnar","vendor":"Postman Demo Tours","durationDays":4,"price":15000,"totalSlots":12,"availableSlots":12,"startDate":"2026-12-03","version":0,"status":"AVAILABLE","departed":false}
```

### 2. READ all packages (GET)
GET http://localhost:8080/api/packages -> **200** (expected 200)
```json
[{"id":1,"code":"EU-CLASSIC-7","name":"European Classics","destinations":"Paris, Rome, Barcelona","vendor":"SkyLine Tours","durationDays":7,"price":1899.00,"totalSlots":20,"availableSlots":18,"startDate":"2026-12-01","version":13,"status":"AVAILABLE","departed":false},{"id":2,"code":"ASIA-SPICE-10","name":"Spice Route Explorer","destinations":"Kochi, Colombo, Bangkok","vendor":"Orient Holidays","d...
```

### 3. READ one package (GET by id)
GET http://localhost:8080/api/packages/33 -> **200** (expected 200)
```json
{"id":33,"code":"PM-DEMO-1795897700501","name":"Kerala Backwaters","destinations":"Kochi, Alleppey, Munnar","vendor":"Postman Demo Tours","durationDays":4,"price":15000.00,"totalSlots":12,"availableSlots":12,"startDate":"2026-12-03","version":0,"status":"AVAILABLE","departed":false}
```

### 4. UPDATE package (PUT)
PUT http://localhost:8080/api/packages/33 -> **200** (expected 200)
```json
{"id":33,"code":"PM-DEMO-1795897700501","name":"Kerala Backwaters Deluxe","destinations":"Kochi, Alleppey, Munnar","vendor":"Postman Demo Tours","durationDays":4,"price":17500,"totalSlots":12,"availableSlots":12,"startDate":"2026-12-03","version":1,"status":"AVAILABLE","departed":false}
```

### 5. DELETE package (DELETE)
DELETE http://localhost:8080/api/packages/33 -> **204** (expected 204)
```json

```

### 6. READ deleted package (expect 404)
GET http://localhost:8080/api/packages/33 -> **404** (expected 404)
```json
{"timestamp":"2026-11-28T20:28:23.008+00:00","status":404,"error":"Not Found","path":"/api/packages/33"}
```

### 7. CREATE without JWT (expect 401)
POST http://localhost:8080/api/packages -> **401** (expected 401)
```json

```

