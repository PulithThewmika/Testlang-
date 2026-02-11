# TestLang++ Mock Backend

Simple HTTP server used to run TestLang++ generated tests locally. It provides a minimal REST API for user registration, login, and CRUD operations.

---

## Quick Start

**Windows:**

```bash
start-backend.bat
```

**Manual:**

```bash
cd backend
javac BackendServer.java
java BackendServer
```

Server starts at **http://localhost:8080**. Press Ctrl+C to stop.

---

## API Endpoints

Base URL: `http://localhost:8080`

### POST `/api/register`

Register a new user.

**Request body (JSON):**

```json
{
  "username": "string",
  "password": "string",
  "email": "string"
}
```

**Responses:**

| Status | Condition |
|--------|-----------|
| 201    | User created; response includes user and `"message": "User registered successfully"` |
| 400    | Missing required fields |
| 409    | Username already exists |

**Response headers:** `Content-Type: application/json`, `X-App: TestLangDemo`

---

### POST `/api/login`

Authenticate and get a token.

**Request body (JSON):**

```json
{
  "username": "string",
  "password": "string"
}
```

**Responses:**

| Status | Condition |
|--------|-----------|
| 200    | Success; body includes `"token":"..."` and user info |
| 401    | Invalid credentials |

**Pre-seeded login:** `username: "admin"`, `password: "1234"` returns 200 and a token.

**Response headers:** `Content-Type: application/json`, `X-App: TestLangDemo`

---

### GET `/api/users/{id}`

Get user by ID.

**Responses:**

| Status | Condition |
|--------|-----------|
| 200    | User found; body: `{"id":..., "username":"...", "role":"..."}` |
| 404    | User not found |

**Response headers:** `Content-Type: application/json`, `X-App: TestLangDemo`

**Pre-seeded users:** `id=42` (admin, ADMIN), `id=1` (user1, USER).

---

### PUT `/api/users/{id}`

Update user (role only in this mock).

**Request body (JSON):**

```json
{
  "role": "GUEST"
}
```

**Responses:**

| Status | Condition |
|--------|-----------|
| 200    | Updated; body includes `"updated": true` and new role |
| 404    | User not found |

**Response headers:** `Content-Type: application/json`, `X-App: TestLangDemo`

---

### DELETE `/api/users/{id}`

Delete user by ID.

**Responses:**

| Status | Condition |
|--------|-----------|
| 200    | Deleted; body includes `"deleted": "true"` |
| 404    | User not found |

**Response headers:** `Content-Type: application/json`, `X-App: TestLangDemo`

---

## Summary Table

| Method | Endpoint             | Body (JSON)                    | Notes                    |
|--------|----------------------|--------------------------------|--------------------------|
| POST   | `/api/register`      | username, password, email     | 201/400/409              |
| POST   | `/api/login`         | username, password            | 200/401                  |
| GET    | `/api/users/{id}`    | —                              | 200/404                  |
| PUT    | `/api/users/{id}`    | role                           | 200/404                  |
| DELETE | `/api/users/{id}`    | —                              | 200/404                  |

All JSON responses use header `X-App: TestLangDemo`. Use this in TestLang++ assertions, e.g. `expect header "X-App" = "TestLangDemo";`.
