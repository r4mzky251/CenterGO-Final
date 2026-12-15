# Center GO: Municipal Barangay Health and Emergency Information System

**Mabini Colleges, Inc.** — College of Computer Studies (Daet, Camarines Norte)  
**Course:** CC 104 – Data Structures and Algorithms in Java  
**Group:** Team **NEVER GROW OLD** (BSCS II – Block C)  
**Members:** Aloc, Florence M. · De Guzman, Khryzel M. · Magana, Ruf A. · San Juan, Edrian Ramz E. · San Miguel, Angelina A. · Talento, Kim Harvey L. · Ubana, Charles Lander L.  
**Instructor:** Ian Godwin G. Agapito  

---

## Final Project Submission Checklist (Requirements 1 to 9)

All required deliverables (Items **1 through 9**) are organized inside this folder (`Center GO/`) and verified ready for final grading:

| # | Requirement | Location in `Center GO/` |
| --- | --- | --- |
| **1** | **Final Manuscript (Chapters 1 to 5)** | [`Center GO - Final Manuscript (Chapters 1 to 5).pdf`](Center%20GO%20-%20Final%20Manuscript%20(Chapters%201%20to%205).pdf) · [`docs/01_Final_Manuscript_Ch1-5.md`](docs/01_Final_Manuscript_Ch1-5.md) |
| **2** | **Java Source Code** | [`backend/src/centergo/`](backend/src/centergo/) (12 Java classes) · [`backend/test/centergo/CenterGoTestSuite.java`](backend/test/centergo/CenterGoTestSuite.java) |
| **3** | **Executable / Deployable Version** | [`dist/CenterGO.jar`](dist/CenterGO.jar) · [`Start_CenterGO.cmd`](Start_CenterGO.cmd) · [`backend/run.cmd`](backend/run.cmd) |
| **4** | **Project Repository** | This repository (`Center GO/`) · [`docs/04_Project_Repository_Guide.pdf`](docs/04_Project_Repository_Guide.pdf) · [`.gitignore`](.gitignore) |
| **5** | **Test Documentation** | [`docs/05_Test_Documentation.pdf`](docs/05_Test_Documentation.pdf) · [`backend/run_tests.cmd`](backend/run_tests.cmd) (26/26 PASS) |
| **6** | **Technical Documentation** | [`docs/06_Technical_Documentation.pdf`](docs/06_Technical_Documentation.pdf) · [`docs/images/`](docs/images/) (5 High-Res Diagrams) |
| **7** | **User Guide** | [`docs/07_User_Guide.pdf`](docs/07_User_Guide.pdf) · [`CenterGO — Daet Barangay Captains Credentials.pdf`](CenterGO%20%E2%80%94%20Daet%20Barangay%20Captains%20Credentials.pdf) |
| **8** | **Presentation File** | [`Center GO – Final Defense.pptx`](Center%20GO%20%E2%80%93%20Final%20Defense.pptx) (24 Slides, Verified Results) |
| **9** | **Team Contribution Report** | [`docs/09_Team_Contribution_Report.pdf`](docs/09_Team_Contribution_Report.pdf) · [`img/`](img/) |

---

## System Overview

**Center GO** is a Java-powered, Abstract Data Type (ADT)-driven web platform backed by a local **MySQL 8.4** database (`center_go`) serving all **25 barangays of Daet, Camarines Norte**.

- **Public Resident Portal (`/`):** Municipal health overview, 25-barangay directory, 10 BHS services, live *HealthCare Programs* bulletin, verified emergency hotlines (911, LGU, PNP, BFP, MDRRMO, 25 barangays), FAQ, and instant **English / Filipino (`EN | FIL`)** switcher.
- **Live Medicine Availability Board (`/medicines/`):** Searchable/filterable live stock counts, dosage forms, status badges (*In stock*, *Low stock*, *Out of stock*), expiry dates, and **Find it nearby** cross-barangay stock suggestions.
- **Dedicated Barangay Station Pages (`/barangay/?barangay=<slug>`):** Per-station medicine shelves and merged local + municipal-wide announcements for all 25 barangays.
- **Protected Admin & Punong Barangay Console (`/admin/`):** Role-based inventory management, Max-Heap Restock Priority dashboard, Category Hierarchy Tree, 20-step LIFO Undo, Programs CRUD, Soft-Delete Archive & Restore, Accounts & `account_audit` ledger (Admin-only), and 5 visual themes.

## Data Structures & Algorithms Implemented in Java (`centergo`)

| Structure / Algorithm | Implementation | Role in Center GO |
| --- | --- | --- |
| **Dynamic Array** | `ArrayList<Medicine>`, `ArrayList<Announcement>`, `Barangays.ALL` | Sequential rendering, filtering, and in-place sorting |
| **Singly Linked List** | `SimpleLinkedList.java` (`Store.activity`) | Bounded 30-entry activity log with O(1) `addFirst()` and recursive `count()` |
| **LIFO Stack** | `SimpleStack.java` (`Store.undoStack`) | Bounded 20-step rolling-cap undo stack reversing stock edits atomically |
| **Binary Search Tree** | `BinarySearchTree.java` | Recursive `insert()`, iterative `search(code)`, and recursive `inOrder()` listing |
| **Binary Max-Heap** | `Store.restockOrder()` & `siftDown()` | Floyd's O(k) build-heap + O(k log k) shortage prioritization |
| **Hierarchical Tree** | `Store.categoryTree()` | 2-level alphabetical `Category -> Dosage Form -> Total Units` roll-up |
| **Hash Map & Hash Set** | `byCode`, `Medicine.stock`, `Accounts.byId`, `categories` | O(1) average lookup by medicine code, `BRG-01..BRG-25`, account ID, and category |
| **Hand-Written Insertion Sort** | `sortByDate()`, `sortByPinned()`, `sortByString()`, `rank()` | Stable featured-first chronological bulletin and formulary sorting |
| **Security & Hashing** | `Accounts.java` | PBKDF2-HMAC-SHA256 (120,000 iterations, 16-byte salt) & SHA-256 8-hour sessions |

---

## Quick Start (One-Click Run)

### 1. Start Local MySQL 8.4
Ensure the local **MySQL84** Windows service is running (`127.0.0.1:3306`) and credentials in `database/app.ini` match your local MySQL installation.
- On a new machine, double-click **`database/import_database.cmd`** to load the pre-populated database (`database/center_go_dump.sql`).

### 2. Launch Center GO
Double-click **`Start_CenterGO.cmd`** (runs the packaged executable `dist/CenterGO.jar`), or run from Command Prompt:
```bat
Start_CenterGO.cmd
```
Then open in your browser:
- **Public Portal:** <http://127.0.0.1:8080/>
- **Medicine Board:** <http://127.0.0.1:8080/medicines/>
- **Barangay Page:** <http://127.0.0.1:8080/barangay/?barangay=alawihao>
- **Admin Console:** <http://127.0.0.1:8080/admin/> (`admin` / `centergo2026`, or any of the 25 Punong Barangay logins in `CenterGO — Daet Barangay Captains Credentials.pdf`)

### 3. Run the Automated Test Suite (26 Test Cases)
```bat
cd backend
run_tests.cmd http://127.0.0.1:8080
```
*(Or run `run_tests.cmd` without arguments for isolated DSA unit and benchmark tests.)*
