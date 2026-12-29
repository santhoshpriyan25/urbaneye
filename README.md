# UrbanEye – Smart Civic Issue Reporting, Tracking & Resolution Platform

> **Note:** the project was renamed from *CivicPulse* to **UrbanEye**. Internal identifiers (Java package `com.civicpulse`, database `civicpulse`, demo emails `@civicpulse.local`) keep the original name so existing setups keep working.

UrbanEye is a full-stack web application where citizens report civic problems (potholes, garbage, water leakage, drainage, streetlights) with **photos and a map location**, and administrators **review, prioritise, assign, resolve and track** them, with **citizen verification** of every fix.

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.3, Spring Web, Spring Data JPA, Spring Security, JWT (jjwt), Bean Validation, Maven |
| Frontend | React 18, TypeScript, Vite, Tailwind CSS, React Router, Axios, Lucide icons, Recharts |
| Maps | Leaflet + OpenStreetMap (react-leaflet) |
| Database | PostgreSQL 16 |
| Storage | Local disk (`backend/uploads`), behind `FileStorageService` (swap for S3 later) |
| Testing | JUnit 5, Mockito, AssertJ, Postman collection |

---

## 1. Features

**Citizen**
- Register / log in (BCrypt-hashed passwords, JWT)
- Report an issue: title, description, category, "who is affected", up to 5 photos, pin on map or "use my location", address
- Automatic complaint ID, e.g. `CP-2026-000012`
- Dashboard: total / pending / resolved / reopened, status bar, recent complaints
- My Complaints with search and status filter
- Complaint details: photos, map, priority explanation, full status timeline
- **Verify resolution**: confirm with a 1–5 rating, or reopen with a reason

**Administrator**
- Dashboard: totals, pending, resolved, high-priority, critical, unassigned, average resolution time, category chart, **geographical issue map**, recent complaints
- Manage Complaints: search + filter by status, category, priority, department; sort by newest / oldest / priority; pagination
- Assign a department, change status (only valid transitions), override priority
- Resolve with remark and **resolution photo evidence**
- **Duplicate detection**: same category, within 150 m, reported within ±7 days; mark duplicates manually
- Analytics: 14-day reported vs resolved trend, status pie, priority, category and department charts

### Status lifecycle (enforced by the backend)
```
SUBMITTED → UNDER_REVIEW → ASSIGNED → IN_PROGRESS → RESOLVED
    └──────────────────────↗                           │ citizen reopens
REOPENED ← ─────────────────────────────────────────────┘
REOPENED → UNDER_REVIEW | ASSIGNED | IN_PROGRESS
```
- Only the reporter can reopen or confirm. Only admins can change status, assign or resolve.
- Moving to ASSIGNED requires a department. RESOLVED is reachable only from IN_PROGRESS.
- Every change is stored in `complaint_updates` (who, when, from → to, remark).

### Smart priority (transparent rules, `PriorityService`)
```
score = category severity (1–5) × 10
      + public impact (Individual 1, Street 2, Neighbourhood 3, City-wide 4) × 8
      + nearby open reports of the same category (within 300 m, last 30 days) × 5   (max 20)
      + age: +5 for every 3 days open                                               (max 20)

score ≥ 70 → CRITICAL   ≥ 50 → HIGH   ≥ 30 → MEDIUM   else LOW
```
Category severities: Road Damage 4, Water Leakage 4, Drainage 4, Garbage 3, Streetlight 2, Other 1.
The breakdown is saved and shown on the complaint (e.g. `severity 40 + impact 24 + nearby reports 5 + age 0 (0 days) = 69`). An hourly job re-scores open complaints as they age. Admin overrides are kept.

---


## What makes UrbanEye different (add-on features)

Existing platforms (FixMyStreet, SeeClickFix, Swachhata, Sahaaya) let officials close a complaint on their own. UrbanEye adds an **accountability layer**:

| Feature | What it does |
|---|---|
| **Verified closure** | A resolution must include a photo. The citizen then has 7 days to confirm or reopen. If they don't respond, the complaint is auto-closed as **UNVERIFIED** and does not count as a verified fix. The dashboard shows the **citizen-verified rate**. |
| **SLA deadlines and overdue alerts** | Every category has a target time (Garbage 24 h, Water Leakage 24 h, Drainage 48 h, Road Damage 72 h, Streetlight 72 h, Other 120 h). Missed deadlines are flagged, logged in the history, and add +15 to the priority score. Admins can change targets. |
| **Department scorecard** | Each department gets a 0-100 score and grade A-E: SLA compliance 40%, citizen-verified rate 25%, (100 - reopen rate) 20%, average rating 15%. |
| **"Me too" support** | When reporting, citizens see open complaints of the same type within 150 m and can support one instead of filing a duplicate. Each supporter adds +5 priority (max 20). The reporter's name is hidden from supporters. |
| **Public transparency page** | `/transparency` needs no login. It shows the city-wide map, resolution and on-time rates, and department grades, with no names, emails or photos. |

An accountability check runs every 5 minutes (`MAINTENANCE_INTERVAL_MS`), and admins can also run it on demand from the Department Scorecard page.

New settings: `REQUIRE_RESOLUTION_PHOTO` (default true), `VERIFY_WINDOW_MINUTES` (default 10080 = 7 days), `MAINTENANCE_INTERVAL_MS` (default 300000).

New endpoints: `GET /api/public/overview` (public), `GET /api/complaints/nearby`, `POST|DELETE /api/complaints/{id}/support`, `GET /api/complaints/supported`, `GET /api/admin/departments/scorecard`, `PATCH /api/admin/categories/{id}/sla`, `POST /api/admin/maintenance/run`, and `overdue=true` / `sort=due|support` on the admin list.

## 2. Project structure
```
civicpulse/
├── backend/                    Spring Boot API
│   ├── pom.xml
│   └── src/main/java/com/civicpulse/
│       ├── config/             SecurityConfig, WebConfig (serves /uploads), DataSeeder
│       ├── controller/         AuthController, ComplaintController, AdminController, MetaController
│       ├── dto/                Request/response records with validation
│       ├── entity/             JPA entities + enums (status, priority, impact, role)
│       ├── exception/          Custom exceptions + GlobalExceptionHandler
│       ├── repository/         Spring Data JPA repositories
│       ├── security/           JwtService, JwtAuthFilter, UserPrincipal
│       └── service/            Auth, Complaint, Priority, DuplicateDetection, FileStorage, Dashboard
├── frontend/                   React + TypeScript (Vite)
│   └── src/  api/ components/ context/ pages/ types.ts
├── database/schema.sql         PostgreSQL DDL (PKs, FKs, CHECK constraints, indexes)
├── postman/                    Postman collection (end-to-end flow with assertions)
├── docker-compose.yml          PostgreSQL (and optionally the full stack)
├── TESTING.md                  Test plan and results
└── DEMO.md                     Step-by-step demo script
```

### Database (7 tables)
`users`, `departments`, `issue_categories`, `complaints`, `complaint_images`, `complaint_updates`, `complaint_feedback`
- users 1 – N complaints · issue_categories 1 – N complaints · departments 1 – N complaints
- complaints 1 – N complaint_images / complaint_updates / complaint_feedback
- complaints.duplicate_of_id → complaints (self-reference)

---

## 3. Setup on Windows

### Prerequisites
| Tool | Version | Check |
|---|---|---|
| JDK | 21 | `java -version` |
| Maven | 3.9+ (or IntelliJ's bundled Maven) | `mvn -v` |
| Node.js | 18 or 20 LTS | `node -v` |
| PostgreSQL | 14+ **or** Docker Desktop | `psql --version` / `docker -v` |

Install with winget (PowerShell):
```powershell
winget install EclipseAdoptium.Temurin.21.JDK
winget install Apache.Maven
winget install OpenJS.NodeJS.LTS
winget install PostgreSQL.PostgreSQL.16     # or: winget install Docker.DockerDesktop
```

### Step 1 – Database
**Option A, Docker:**
```powershell
cd civicpulse
docker compose up -d db
```
**Option B, installed PostgreSQL** (open *SQL Shell (psql)* as `postgres`):
```sql
CREATE USER civicpulse WITH PASSWORD 'civicpulse';
CREATE DATABASE civicpulse OWNER civicpulse;
```
Tables are created automatically on first start. You can also run `database/schema.sql` yourself.

### Step 2 – Backend (port 8080)
```powershell
cd civicpulse\backend
mvn test                 # run unit tests
mvn spring-boot:run
```
Look for `Started CivicPulseApplication` and `Seeded ADMIN account`. Check: http://localhost:8080/api/health

To override settings, set environment variables first, e.g.:
```powershell
$env:DB_PASSWORD="mypassword"; $env:JWT_SECRET="a-long-random-secret"; mvn spring-boot:run
```

### Step 3 – Frontend (port 5173)
```powershell
cd civicpulse\frontend
npm install
npm run dev
```
Open http://localhost:5173. Vite forwards `/api` and `/uploads` to the backend, so no CORS setup is needed in development.

### Default accounts
| Role | Email | Password |
|---|---|---|
| Admin | admin@civicpulse.local | Admin@123 |
| Citizen (demo) | citizen@civicpulse.local | Citizen@123 |

Change the admin account with `ADMIN_EMAIL` / `ADMIN_PASSWORD`. Public registration always creates CITIZEN accounts.

### Configuration (environment variables)
| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/civicpulse` | JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `civicpulse` / `civicpulse` | DB credentials |
| `JWT_SECRET` | dev value | **Change in production** |
| `JWT_EXPIRATION_MS` | `86400000` (24 h) | Token lifetime |
| `CORS_ORIGINS` | `http://localhost:5173,...` | Allowed frontends |
| `UPLOAD_DIR` | `uploads` | Image folder |
| `DUPLICATE_RADIUS_METERS` / `DUPLICATE_WINDOW_DAYS` | `150` / `7` | Duplicate rules |
| `VITE_API_URL` (frontend `.env`) | empty (use proxy) | Backend URL if not proxied |

The default map centre is Madurai. Change `DEFAULT_CENTER` in `frontend/src/components/MapViews.tsx` for your city.

### Full stack with Docker (optional)
```powershell
docker compose up -d --build     # app on http://localhost:3000
```

---

## 4. REST API

All endpoints except auth, health, categories, departments and `/uploads/**` need `Authorization: Bearer <token>`. `/api/admin/**` needs role ADMIN (URL rule **and** `@PreAuthorize`).

| Method | Endpoint | Role | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Register citizen → token |
| POST | `/api/auth/login` | public | Login → token + user |
| GET | `/api/auth/me` | any | Current user |
| GET | `/api/categories`, `/api/departments` | public | Lookup data |
| POST | `/api/complaints` (multipart: `data` JSON + `images[]`) | any | Create complaint |
| POST | `/api/complaints` (JSON) | any | Create without photos |
| GET | `/api/complaints/mine` | any | My complaints |
| GET | `/api/complaints/dashboard` | any | Citizen stats |
| GET | `/api/complaints/{id}` | owner/admin | Details + history |
| POST | `/api/complaints/{id}/images` | owner | Add photos |
| POST | `/api/complaints/{id}/confirm` `{rating, comment}` | owner | Confirm resolution |
| POST | `/api/complaints/{id}/reopen` `{reason}` | owner | Reopen |
| GET | `/api/admin/dashboard` | admin | Stats, charts, map points |
| GET | `/api/admin/complaints?status&categoryId&priority&departmentId&q&page&size&sort` | admin | Search |
| GET | `/api/admin/complaints/{id}` | admin | Details |
| PATCH | `/api/admin/complaints/{id}/status` `{status, remark}` | admin | Change status |
| PATCH | `/api/admin/complaints/{id}/assign` `{departmentId, remark}` | admin | Assign department |
| PATCH | `/api/admin/complaints/{id}/priority` `{priority, reason}` | admin | Override priority |
| POST | `/api/admin/complaints/{id}/resolve` (multipart: `remark`, `images[]`) | admin | Resolve with evidence |
| GET | `/api/admin/complaints/{id}/duplicates` | admin | Possible duplicates |
| PATCH | `/api/admin/complaints/{id}/duplicate-of` `{originalId}` | admin | Mark duplicate |
| GET | `/api/admin/duplicates` | admin | All duplicate groups |
| POST | `/api/admin/priorities/recalculate` | admin | Re-score open complaints |

Error format (all errors):
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/complaints", "fieldErrors": { "title": "Title must be 5-150 characters" } }
```

### Security and validation
- BCrypt password hashing. Stateless JWT (HS256). Passwords need 8+ characters with a letter and a number.
- Role checks on the server, plus ownership checks (citizens see only their own complaints).
- Bean Validation on every request DTO. Lat/lng ranges and status transitions are validated.
- Uploads: JPG, PNG or WEBP only, ≤ 5 MB each, ≤ 5 per complaint. The file signature (magic bytes) is checked, files get random UUID names, and paths are protected against traversal.
- Consistent JSON errors for 400 / 401 / 403 / 404 / 409 / 413 / 500.

---

## 5. Testing
See [TESTING.md](TESTING.md). Quick start:
```powershell
cd backend; mvn test
```
Then import `postman/UrbanEye.postman_collection.json` and run it in Collection Runner.

## 6. Screenshots
Capture these after running the app and save them in `docs/screenshots/`:
`landing.png`, `login.png`, `register.png`, `citizen-dashboard.png`, `report-issue.png`, `my-complaints.png`, `complaint-details.png`, `admin-dashboard.png`, `manage-complaints.png`, `analytics.png`

<!-- ![Admin dashboard](docs/screenshots/admin-dashboard.png) -->

## 7. Future work
Email/SMS notifications, AWS S3 storage, PostGIS radius queries, ward-based geo filters, department staff role, public transparency map.
