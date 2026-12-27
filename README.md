# SIT Equipment Maintenance Tracker

An object-oriented Java **desktop application** (Swing) for managing
laboratory equipment maintenance at **Shaggar Institute of Technology (SIT)**.
It tracks the asset inventory, handles fault-report tickets through a defined
workflow, schedules recurring maintenance, keeps an audit trail, and produces
summary reports such as Mean Time to Repair (MTTR).

Built with plain Java (JDK 17+, **no external libraries** — plain Swing with a
hand-rolled flat theme) and an **in-memory demo database** pre-seeded with
realistic data, so the application is fully explorable immediately after
startup.

---

## Quick start

Requirements: a JDK, version 17 or newer (records are used).

```bash
javac -d out $(find src -name '*.java')
java -cp out com.sit.tracker.Main
```

On Windows:

```bat
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
java -cp out com.sit.tracker.Main
```

Notes:

- The bundled Space Grotesk typeface loads from `src/fonts/`
  automatically — no extra install steps (SIL OFL 1.1 license included).
- The window opens small and centered — sized to fit any screen — and
  reflows freely when resized; it also carries a custom teal app icon
  drawn in code — no image assets needed.

A desktop window opens with the login screen. Run the built-in verification
suite (29 checks covering RBAC, the ticket lifecycle, assignment rules, MTTR,
response SLA, anchored rescheduling and the audit trail — headless, console
output) with:

```bash
java -cp out com.sit.tracker.Main --selftest
```

### Demo accounts

| Username | Password  | Role                    | Person          |
|----------|-----------|-------------------------|-----------------|
| admin    | admin123  | Facility Administrator  | Abebe Kebede    |
| tech1    | tech123   | Technician              | Tigist Hailu    |
| tech2    | tech123   | Technician              | Dawit Alemu     |
| user1    | user123   | General User            | Hanna Tesfaye   |
| user2    | user123   | General User            | Chala Gudeta    |
| user3    | user123   | General User            | Meron Fikru     |

> Log in as different roles to see the navigation change: the sidebar only
> lists sections the role is allowed to use, buttons a role may not use are
> hidden entirely, and the service layer enforces the same rules again
> underneath the UI.

---

## The desktop UI

- **Login dialog** — brand header, credential check against the user store,
  inline error message on bad credentials, and the demo account hint.
- **Main window** — a dark navigation rail (Dashboard, Assets, Fault Tickets,
  Maintenance, Reports, Audit Log, Users) with the signed-in user's card and
  a logout button; content panels on the right. Sections and buttons are
  filtered by the logged-in role's permissions.
- **Dashboard** — role-aware statistic cards (assets, in service, faulty,
  open tickets, overdue plans, MTTR), the maintenance plans due within 14
  days, and recent institute activity (or the user's own tickets for roles
  without audit access).
- **Assets** — searchable inventory table with status pills; dialogs to
  register an asset (returning its QR payload), change its operational status
  and view full details.
- **Fault tickets** — ticket table with All / Open / Mine filters, urgency and
  status pills, and a **ticket workbench** dialog: summary facts, the working
  history, and role-filtered actions to assign technicians, move the status
  through the guarded lifecycle (each move requires a note) and add notes.
- **Maintenance** — recurring plans with a colored due/overdue state column,
  the service history of the selected asset, and dialogs to create plans,
  pause/resume them and record completed services (which push the cycle
  forward).
- **Reports** — MTTR (overall and per urgency), open tickets by status and by
  urgency, asset status overview, and the overdue-plan table.
- **Audit log** — the institute-wide trail, newest first.
- **Users** (administrators only) — account list, create-user dialog and
  role changes (self-demotion is blocked in the demo).

---

## Features

- **Role-based access control (RBAC)** for General Users, Technicians and
  Facility Administrators (see the matrix below).
- **Asset inventory**: serial numbers, building/room locations, operational
  status (`In Service`, `Under Maintenance`, `Faulty`, `Retired`), purchase
  date and a QR payload — the text encoded in the QR label stuck on the
  device (`SIT-ASSET|AST-003|SN:ELO-0982|ROOM:A-204|DC Power Supply`).
- **Fault-report tickets** with urgency (`Low`, `Medium`, `High`, `Critical`,
  each with a target first-response time) and the lifecycle
  `Reported -> Under Review -> In Repair -> Resolved`, including reopen.
  Illegal transitions (e.g. `Reported -> Resolved`) are rejected with an
  explanation. Reporting a fault automatically flags the asset as `Faulty`.
- **Scheduled maintenance cycles**: recurring plans per asset (e.g. "calibrate
  every 180 days") with next-due tracking, overdue detection and
  pause/resume. Recording a service pushes the cycle forward automatically.
- **Maintenance history / audit logs**: every service action is written to an
  institute-wide audit trail (who, what, when), and each ticket keeps its own
  working history (status changes, assignments, notes).
- **Summary reports**: MTTR overall and per urgency, open tickets by status
  and by urgency, asset status overview, overdue maintenance plans.

---

## RBAC matrix

| Capability                                  | General User | Technician | Facility Admin |
|---------------------------------------------|:---:|:---:|:---:|
| View assets / search                        | yes | yes | yes |
| Report a fault (create ticket)              | yes | yes | yes |
| View own tickets                            | yes | yes | yes |
| View all tickets                            | –   | yes | yes |
| Assign tickets to technicians               | –   | yes | yes |
| Advance ticket status / reopen / add notes  | –   | yes | yes |
| Update asset status                         | –   | yes | yes |
| View maintenance schedule                   | –   | yes | yes |
| Record maintenance service                  | –   | yes | yes |
| View summary reports (MTTR, open tickets)   | –   | yes | yes |
| Register new assets                         | –   | –   | yes |
| Retire assets                               | –   | –   | yes |
| Create / pause maintenance plans            | –   | –   | yes |
| View audit log                              | –   | –   | yes |
| Manage users (create, change roles)         | –   | –   | yes |

The policy lives in one place — `auth/AccessControl.java` — as a static
`Role -> Set<Permission>` matrix. Services call `AccessControl.check(...)`
before every protected operation; the UI calls `AccessControl.can(...)` to
build the sidebar and hide buttons.

---

## Project structure

```
src/com/sit/tracker/
├── Main.java                 composition root: builds store + services, starts UI
├── model/                    entities and enums (pure data, no I/O)
│   ├── User, Asset, Ticket, MaintenancePlan, MaintenanceRecord, AuditLog
│   └── Role, Permission, AssetStatus, TicketStatus, Urgency, MaintenanceType
├── auth/                     RBAC: AccessControl (policy matrix), Session,
│                             AccessDeniedException
├── repository/               persistence abstraction
│   ├── Repository<K,T>       generic interface (swap-in point for a real DB)
│   ├── InMemoryRepository    thread-safe demo implementation
│   ├── DataStore             demo database + human-readable id generator
│   └── Identifiable          entities expose their id
├── service/                  business logic (all RBAC checks happen here)
│   ├── AuthService           login/logout, user management
│   ├── AssetService          inventory + status transitions + QR payload
│   ├── TicketService         ticket workflow with lifecycle guard
│   ├── MaintenanceService    plans, due/overdue, service records
│   ├── ReportService         MTTR, open tickets, asset overview
│   └── AuditService          audit trail writer/reader
├── ui/                       Swing desktop front-end
│   ├── SwingApp              login flow (login -> main window -> back to login)
│   ├── LoginDialog           credential check with inline errors
│   ├── MainFrame             navigation rail, role-filtered sections, user card
│   ├── Theme                 flat look: palette, fonts, buttons, tables, pills
│   ├── FormDialog            base class for the data-entry dialogs
│   ├── DashboardPanel        role-aware stat cards, due soon, recent activity
│   ├── AssetsPanel           inventory table + register/status/details dialogs
│   ├── TicketsPanel          ticket table, report-fault and workbench dialogs
│   ├── MaintenancePanel      plan table, history, create/record dialogs
│   ├── ReportsPanel          MTTR band, workload cards, overdue table
│   ├── AuditPanel            audit trail table
│   ├── UsersPanel            account management (admins only)
│   └── AppContext            service bundle (wiring record, shared by UIs)
└── demo/
    ├── DemoData              seeds users, assets, tickets, plans, history
    └── DemoSelfTest          27 built-in verification checks (--selftest)
```

**Design notes**

- Layered architecture: `model` <- `service` <- `ui`, with `repository` behind
  a generic interface. To move to a real database later, implement
  `Repository<K,T>` with JDBC/JPA and change one line in `Main.bootstrap()` —
  no service or UI code changes.
- All RBAC enforcement is centralized in `AccessControl`; adding a role or
  permission touches one file, and both the sidebar and the services pick it
  up.
- The ticket lifecycle is a guarded state machine (`ALLOWED_TRANSITIONS` map);
  illegal moves fail fast with a message listing valid options.
- MTTR = average elapsed time from ticket creation to resolution, in hours,
  over all resolved tickets.
- Passwords are stored in plain text **for the demo only** — a production
  deployment would hash them and authenticate against the institute's
  directory service.

---

## What you'll see (abbreviated)

1. The login dialog: sign in with `admin` / `admin123` (bad credentials show
   an inline error and keep the form filled).
2. The dashboard for Abebe Kebede (Facility Administrator): six statistic
   cards — 12 assets, 6 in service, 4 faulty, 5 open tickets, 2 overdue plans
   and **MTTR 40.0 h** (based on the 3 resolved seeded tickets) — plus the
   plans due soon and the recent-activity feed.
3. Fault Tickets → *Report fault* → pick an asset and urgency → the asset is
   flagged `Faulty` and a new ticket appears. Select a ticket → *Work on
   ticket* → assign a technician, move it through the lifecycle (each move
   asks for a note; illegal moves are impossible from the UI *and* the
   service), watch the history grow.
4. Log out and sign in as `user1` — the sidebar shrinks to Dashboard, Assets
   and Fault Tickets, and the ticket filter is locked to "Reported by me".

The seeded dataset always produces live-looking numbers: tickets and
maintenance dates are relative to the moment the app starts.

---

## Build-up history (6 commits)

The repository tells the design story in six steps. Each commit compiles and
runs on its own, so you can check out any point in the history:

| # | Commit | What changed |
|---|--------|--------------|
| 1 | `Add single-file console prototype (Main.java)` | Everything — data, logic, menus — in one default-package `Main.java` with hardcoded demo data and `[DEBUG]` prints. |
| 2 | `Extract domain model into the com.sit.tracker.model package` | `Asset`, `Ticket` and their enums move into `src/com/sit/tracker/model/` and are imported from the console class; the single root file is deleted; `run.sh` / `run.bat` added. |
| 3 | `Classify storage: move all data behind a repository package` | New `repository/` package (`Repository` interface, thread-safe `InMemoryRepository`, `DataStore` with human-readable ids); entities implement `Identifiable`; Main keeps no lists or id counters of its own. |
| 4 | `Add service layer, audit trail and seeded demo data` | Business rules (fault reporting with auto-flag, guarded ticket lifecycle, assignment, notes) move from the console class into `service/`; every change is audited; `demo/DemoData` replaces hardcoded seed lists. |
| 5 | `Add maintenance scheduling, MTTR reports and the ui package` | Recurring maintenance plans with due/overdue tracking and service history; `ReportService` (MTTR, open-ticket stats); input handling and menus extracted into `ui/` (`ConsoleIO`, `AppUI`, `AppContext`). |
| 6 | `Replace console front-end with a Java Swing desktop UI; add login and RBAC` | `User`/`Role`/`Permission` and the `auth/` RBAC matrix; the console screens are swapped for the Swing desktop app (login dialog, navigation rail, dashboard, tables and workbench dialogs) behind the unchanged `AppContext`; services enforce permissions underneath; built-in 27-check self-test; README and VS Code configs; `[DEBUG]` prints and the console classes removed. |
