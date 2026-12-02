# Invoxa – Authentication, Session & Database Connectivity Architecture

This document describes the Phase 1 authentication, session management, route protection, and MySQL database connectivity implementation for **Invoxa – Intelligent Billing and Inventory Management System**.

---

## 1. Component Overview

| Layer | Class | Responsibility |
| --- | --- | --- |
| **Filter** | `com.smartbilling.filter.AuthenticationFilter` | Intercepts `/*` requests, normalizes paths, permits only explicit public routes, enforces valid `ADMIN` session state, and adds no-cache headers on protected pages. |
| **Controller** | `com.smartbilling.controller.AuthController` | Handles `GET /auth/login`, `POST /auth/login`, `/auth/logout`, and `/auth`, including server-side validation, session rotation, and graceful database error reporting. |
| **Service** | `com.smartbilling.service.AuthService` | Validates username/password format and lengths, authenticates against `UserDAO`, verifies BCrypt hashes (with legacy plain-text compatibility), enforces `ADMIN` role, and strips passwords from returned `User` instances. |
| **Utility** | `com.smartbilling.util.PasswordUtil` | Generates and verifies BCrypt password hashes (`$2a$` / `$2b$` / `$2y$`, cost factor `10`). |
| **DAO** | `com.smartbilling.dao.UserDAO` | Executes parameterized JDBC queries (`PreparedStatement`) against `users` with input guards and structured SQL error logging. |
| **Database** | `com.smartbilling.util.DBConnection` | Loads `src/main/resources/db.properties`, validates required properties at startup, configures login timeout (`10s`), provides JDBC connections, and classifies MySQL errors. |

---

## 2. Authentication & Session Workflow

1. **Unauthenticated Access:**
   - Any browser request to a protected route (e.g. `/dashboard`, `/products`, `/billing`, `/invoices/**`) without a valid `ADMIN` session is redirected to `/auth/login`.
   - Unauthenticated AJAX/API calls (`X-Requested-With: XMLHttpRequest`, `Accept: application/json`, or `/api/` paths) receive HTTP `401 Unauthorized` JSON (`{"error":"Unauthorized","message":"Authentication required"}`).
   - Path traversal sequences (`..`, `%2e%2e`, `\`) are rejected with HTTP `400 Bad Request`.
   - Public routes are restricted to `/`, `/index.jsp`, `/favicon.ico`, `/auth`, `/auth/`, `/auth/login`, `/auth/logout`, `/support`, `/support/**`, `/css/**`, `/js/**`, `/images/**`, and `/error/**`.

2. **Login Input Validation & Verification:**
   - **Username:** required, trimmed, `3–50` characters, pattern `^[a-zA-Z0-9._-]+$`.
   - **Password (login):** required, non-blank, `4–72` characters.
   - **Password (registration):** required, non-blank, `8–72` characters, hashed via `PasswordUtil.hashPassword`.
   - **Role check:** only users with role `ADMIN` are permitted to authenticate.
   - **Sanitization:** `AuthService.authenticate` returns a `User` object with `password = null` so credentials/hashes are never stored in `HttpSession`.

3. **Session Rotation & Timeout:**
   - Anonymous `GET /auth/login` requests inspect `request.getSession(false)` without creating empty sessions.
   - On successful `POST /auth/login`, any pre-existing session is invalidated before creating a fresh `HttpSession` (session fixation protection).
   - Session attributes populated: `loggedInUser`, `username`, `role`, and `loginTime`, with `maxInactiveInterval` set to `1800` seconds (30 minutes, matching `WEB-INF/web.xml`).

4. **Logout & Browser Cache Protection:**
   - `/auth/logout` clears session attributes and calls `session.invalidate()` only when an active session exists.
   - Protected routes and auth views emit `Cache-Control: no-cache, no-store, must-revalidate`, `Pragma: no-cache`, and `Expires: 0` so browser Back navigation cannot expose cached authenticated pages after logout.

---

## 3. MySQL Connectivity & Configuration

Database settings are read from `src/main/resources/db.properties`:

```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/smart_billing
db.username=smartbilling_user
db.password=StrongPassword@123
```

### Error Handling Guarantees
- **Startup validation:** `DBConnection` verifies that `db.properties` exists and `db.driver`, `db.url`, `db.username`, and `db.password` are present.
- **Connection timeout & diagnostics:** `DriverManager.setLoginTimeout(10)` prevents indefinite hangs; SQL failures are classified (`28000`/1045 authentication error, `1049` unknown database, `08*` unreachable server) and logged via `java.util.logging.Logger` without logging passwords.
- **Graceful login feedback:** Database connectivity exceptions during `POST /auth/login` are caught by `AuthController` and shown on the login screen (`"Unable to connect to the database. Please try again later."`) instead of crashing with a 500 error.

---

## 4. Running Authentication Tests

Run the Maven test suite (or the authentication/database tests specifically):

```bash
mvn test
```

Targeted authentication & database tests:

```bash
mvn test -Dtest=AuthServiceTest,AuthControllerTest,AuthenticationFilterTest,PasswordUtilTest,DBConnectionTest
```
