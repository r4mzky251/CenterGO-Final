# Center GO — Quick Run & Build Guide

Two clean halves with zero external build tools:
- `frontend/` — Static HTML5, CSS3, Vanilla JS, self-hosted fonts, maps, and bilingual (`EN`/`FIL`) scripts.
- `backend/` — Plain Java 17+ HTTP server (`centergo.Server`) + DSA engine + MySQL JDBC driver (`backend/lib/mysql-connector-j-8.4.0.jar`).
- `dist/` — Packaged executable JAR (`dist/CenterGO.jar`) ready for one-click launch.
- `database/` — Local MySQL 8.4 schema (`schema.sql`), portable hex-blob backup (`center_go_dump.sql`), and local config (`app.ini`).

## Option 1 — Run the Packaged Executable JAR (Recommended)

Double-click **`Start_CenterGO.cmd`** in the project root, or run:

```bat
Start_CenterGO.cmd          :: http://127.0.0.1:8080
Start_CenterGO.cmd 9090     :: http://127.0.0.1:9090
```

## Option 2 — Compile and Run Directly from Java Source

Double-click **`backend\run.cmd`**, or run manually from the `Center GO` root:

```bat
javac --release 17 -d backend\out backend\src\centergo\*.java
java -cp "backend\out;backend\lib\*" centergo.Server 8080 frontend
```

## Option 3 — Import Populated Database on a Fresh Machine

Ensure MySQL 8.4 is running and `database\app.ini` has valid credentials, then double-click:

```bat
database\import_database.cmd
```

## Run Automated Tests (26 Cases)

```bat
cd backend
run_tests.cmd                         :: Part 1 (10 DSA unit & benchmark tests)
run_tests.cmd http://127.0.0.1:8080   :: Full 26 tests (DSA + live HTTP/MySQL)
```

## Key URLs

- Public Resident Portal: <http://127.0.0.1:8080/>
- Live Medicine Availability Board: <http://127.0.0.1:8080/medicines/>
- Sample Barangay Station Page: <http://127.0.0.1:8080/barangay/?barangay=alawihao>
- Admin & Punong Barangay Console: <http://127.0.0.1:8080/admin/>
- Live Health & MySQL Probe: <http://127.0.0.1:8080/api/health>

## Default Accounts

- **Main Administrator:** `admin` / `centergo2026`
- **Barangay Health Worker:** `bhw` / `health2026`
- **25 Punong Barangays:** See `CenterGO — Daet Barangay Captains Credentials.pdf` (e.g., `capt.alawihao` / `PB-Alawihao@001RP`)
