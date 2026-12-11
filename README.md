# Appointment Booking Platform

Angular 20 · Spring Boot 3.5 (Java 17+) · MySQL 8

## What goes where

| Folder / file          | Open it in                    | What to do                       |
|------------------------|-------------------------------|----------------------------------|
| `database/schema.sql`  | **MySQL Workbench**           | Open and execute (once)          |
| `backend/`             | **IntelliJ IDEA**             | Open `pom.xml`, run the app      |
| `frontend/`            | IntelliJ terminal (or VS Code)| `npm install`, `npm start`       |

## Install first
JDK 17 or newer, IntelliJ IDEA, MySQL Server 8 + MySQL Workbench, Node.js 22 LTS.

## Step 1: MySQL Workbench
1. Connect to your local MySQL server.
2. File > Open SQL Script > `database/schema.sql`.
3. Click the lightning-bolt button. It creates `booking_db`, the tables and demo data.
   Warning: re-running it erases `booking_db`.

## Step 2: IntelliJ (backend)
1. File > Open > select `backend/pom.xml` > "Open as Project". Wait for Maven to download.
2. If asked, enable **annotation processing** (needed by Lombok).
3. In `src/main/resources/application.properties`, set your MySQL username and password
   (defaults: `root` / `root`).
4. Run `BookingApplication`.
5. API docs: http://localhost:8080/swagger-ui.html
   (call `/api/auth/login`, then click "Authorize" and paste the token).

## Step 3: frontend
    cd frontend
    npm install
    npm start
Open http://localhost:4200

## Demo logins (password for all: `Password@123`)
| Role     | Email |
|----------|-------|
| Admin    | admin@demo.com |
| Provider | asha@demo.com, vikram@demo.com |
| Customer | customer@demo.com, customer2@demo.com |

## Design notes (for your review/demo)
**Double-booking.** Booking, rescheduling and status changes lock the provider row
(`SELECT ... FOR UPDATE`), then re-check availability in the same `READ_COMMITTED`
transaction. Two simultaneous requests are processed one after the other; the second gets
HTTP 409. The rule is enforced by the application, so manual SQL inserts bypass it.

**Time zones.** Timestamps are stored in UTC. Working hours are local times in
`app.business-zone` (Asia/Kolkata). The API sends ISO-8601 UTC; Angular shows business time.

**Status flow.** PENDING > CONFIRMED > COMPLETED; PENDING or CONFIRMED > CANCELLED.
PENDING also holds the slot. Customers can only cancel or reschedule their own bookings,
up to `app.cancellation-cutoff-hours` before the start. Rescheduling returns to PENDING.

**Security.** JWT, BCrypt passwords. Another customer's booking returns 404.

**Bonus features.** Waitlist (shown as "slot has opened" in the app), rescheduling,
reminder job (writes to the console log, no real email), utilization report.

**Additions to the suggested API.** auth (register, login), service and provider create/update,
`PUT /api/bookings/{id}/reschedule`, waitlist, utilization, config.

**Using PostgreSQL instead** (the brief lists it): replace `mysql-connector-j` with
`org.postgresql:postgresql`, change the datasource URL, and adapt `schema.sql`
(`BIGSERIAL`, `TIMESTAMPTZ`, no `AUTO_INCREMENT`). Check this with your mentor.

## Tests
* API end-to-end (in-memory H2, no MySQL needed): right-click `BookingFlowTest` > Run.
* Browser end-to-end: with backend and frontend running, `npx playwright install chromium`
  once, then `npm run e2e`.

## Troubleshooting
* `Access denied for user`: wrong MySQL password in `application.properties`.
* `Unknown database 'booking_db'`: run Step 1.
* Port 8080 in use: stop the other program, or change `server.port` and `proxy.conf.json`.
