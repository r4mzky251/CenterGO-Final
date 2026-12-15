# Center GO — local MySQL

This folder holds the local MySQL database that the Java backend now uses. The
console, the public site and MySQL Workbench all read and write the same rows:
an account created in the console appears in Workbench, a stock count edited in
Workbench appears on the site at the next request, and a bulletin post edited in
either place is the same row.

## What is installed

| Item | Value |
| --- | --- |
| Server | MySQL Community Server 8.4.3 (bundled with Laragon) |
| Address | `127.0.0.1:3306` |
| Database | `center_go` |
| Application user | `center_go_app` |
| Workbench profile | **Center GO (local)** |
| Data directory | `C:\laragon\data\mysql` |
| Server binary | `C:\laragon\bin\mysql\mysql-8.4.3-winx64\bin\mysqld.exe` |
| JDBC driver | `backend/lib/mysql-connector-j-8.4.0.jar` |

Passwords are **not** in this file. They are in `database/credentials.txt`,
which also lists the `root` administrator login.

The backend reads its connection details from **`database/app.ini`**:

```
[client]
host=127.0.0.1
port=3306
database=center_go
user=center_go_app
password=...
```

`app.ini` is git-ignored, like `credentials.txt` and `root.ini`. Start the
backend with `-Dcentergo.db=<path>` to use a different connection file.

## Tables

| Table | Holds | Current rows |
| --- | --- | --- |
| `barangays` | The 25 barangays and their main-station flags | 25 |
| `accounts` | Sign-in accounts, roles, station links and password hashes | 26 |
| `sessions` | Open sign-ins: token hash, account and eight-hour expiry | one per signed-in browser |
| `account_audit` | Who created, edited, disabled, reset or removed an account | grows with each account change |
| `medicines` | The catalog: code, name, category, form, unit, reorder level, expiry | 25 |
| `station_stock` | Units of one medicine at one barangay | 625 |
| `stock_movements` | Restock and dispense history | grows with each stock move |
| `announcements` | The Care programme bulletin: optional station scope, pinned posts and metrics | 8 |

`station_stock` has one row for every medicine and barangay pair, including
zero counts, which is how the app knows a station does not carry a line.

The `accounts` table stores the PBKDF2-SHA256 salt and hash; no plaintext
password is copied. `stock_movements` keeps the medicine and barangay names as
snapshots, so history survives if a medicine is removed later.

## Schema

`database/schema.sql` creates the eight tables with `CREATE TABLE IF NOT EXISTS`.
The backend applies it on every start, skipping `CREATE DATABASE` and `USE`
because it connects as `center_go_app` (that user has all privileges on
`center_go`). To run it by hand:

```
mysql --defaults-extra-file=database/root.ini < database/schema.sql
```

## How the backend uses it

- **Accounts** are read from MySQL on every sign-in and every account page, and
  created, edited, disabled or removed directly in the `accounts` table. Every
  one of those actions writes a row to `account_audit` with the acting
  administrator, the account, the action and a short detail; the console's
  Accounts desk shows the latest 20, and Workbench can read the whole table.
- **Sessions** are rows in `sessions`, keyed by a SHA-256 hash of the browser's
  token with an eight-hour `expires_at`. A restart keeps people signed in;
  signing out, changing a password, disabling an account or deleting an account
  removes the matching rows. Workbench can see who is signed in by joining
  `sessions` to `accounts` on `account_id`.
- Accounts and sessions exist only in MySQL. A database that has never held
  accounts gets the seeded directory (`admin` / `portal2026`, two staff and one
  account per barangay); there are no JSON data files to import.
- **Stock** is read from `medicines` and `station_stock` on every request, so an
  edit made in Workbench is visible without restarting the backend. A restock or
  dispense updates `station_stock` and appends to `stock_movements` in one
  transaction.
- **The bulletin** is read from `announcements` on every request. A post
  published, edited, pinned or deleted in the console is a row Workbench sees;
  an edit made in Workbench appears on the public site at the next poll.
  `barangay_code` is nullable: `NULL` means a station-wide notice shown on all
  25 station pages, while a code such as `BRG-01` keeps the post on that
  station's page. A station page shows its own posts plus the station-wide
  ones. Set or clear the column in Workbench, or pick the station in the
  console's announcement form.
- **Health** — `GET /api/health` probes MySQL with `SELECT 1` and answers `200`
  with `ok` and a `database` object. The console header and the sign-in gate show
  the same check and refresh it every 15 seconds. If MySQL disappears after the
  backend started, other API calls answer `503` with a readable message.
- **Outages** — the backend starts even when MySQL is down. The console and
  `/api/health` report `connected: false` with the reason, and every data request
  answers `503`. Starting MySQL is enough: the next request applies the schema,
  loads the counters and works again, with no backend restart. `run.cmd` also
  runs `database/start-mysql.cmd` before it starts.

A new database starts with no medicines and no bulletin posts; stock and posts
come from the console or MySQL Workbench. The backend keeps the 25 barangay
rows current and never overwrites accounts or counts that are already there.
Accounts are seeded only when the `accounts` table is empty.

## Start and stop the server

MySQL is not installed as a Windows service, so it does not start with the PC.

- Double-click **`start-mysql.cmd`** to start it.
- Double-click **`stop-mysql.cmd`** to stop it.

The scripts use `database/root.ini` for the administrator login. After starting,
open MySQL Workbench and double-click **Center GO (local)**.

On the first connection Workbench asks for the password. Copy the
`Application password` from `database/credentials.txt`, check **Store in Vault**,
and click OK. Then open the `center_go` schema in the sidebar.

The backend starts even while MySQL is down; the console reports the database
as unreachable, and the next request after MySQL returns works again without a
restart. See the Outages note above.

## Notes

- The server listens on `127.0.0.1` only. It is a local development database.
- Do not start a second MySQL instance from Laragon while this one is running;
  both use port 3306.
- `start-mysql.cmd` reports an error if port 3306 is already taken or the server
  fails to start; the detailed log is `C:\laragon\data\mysql.err`.
- Do **not** delete `C:\laragon\data\mysql` — that directory holds the database
  and the account passwords. Deleting it means re-initializing the server and
  resetting the credentials in `database/credentials.txt`.
- Keep `credentials.txt`, `app.ini` and `root.ini` private. All three are ignored
  by the included `.gitignore`.
