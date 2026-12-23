# Opening and Running in VS Code

Step-by-step guide to open, run and debug the SIT Equipment Maintenance
Tracker in Visual Studio Code. Total time: about 5 minutes (plus the one-time
JDK and extension install).

---

## 1. One-time setup (if not already installed)

### a) Install a JDK (version 17 or newer)

This is the Java Development Kit — a plain JRE is not enough because the
project is compiled with `javac`.

- Recommended: [Eclipse Temurin JDK 17 or 21](https://adoptium.net/temurin/releases)
  (choose your OS, x64, `.msi` on Windows / `.pkg` or `.dmg` on macOS / `.deb`
  or `.tar.gz` on Linux).
- Windows/macOS installer: keep **"Set JAVA_HOME"** and **"Add to PATH"**
  enabled.
- Verify in a terminal: `java -version` and `javac -version` (both must work).

### b) Install VS Code + the Java extensions

1. Install [Visual Studio Code](https://code.visualstudio.com/).
2. Open the Extensions view (`Ctrl+Shift+X` / `Cmd+Shift+X`).
3. Search for and install **Extension Pack for Java** (by Microsoft). It
   bundles the Java language support, debugger and test runner.

---

## 2. Open the project

1. Unzip `sit-maintenance-tracker.zip` anywhere you like.
2. In VS Code: **File → Open Folder...** (Ctrl+K Ctrl+O) and select the
   `sit-maintenance-tracker` folder.
3. If VS Code asks "Do you trust the authors of the files in this folder?" —
   click **Yes, I trust the authors**.
4. Look at the bottom-right status bar: the Java extension imports the
   project (a small spinner says "Java: Ready" when done — usually a few
   seconds). The project ships with `.vscode/settings.json` pointing the
   extension at `src/`, so no manual configuration is needed.

## 3. Run the application

Pick any of these three ways:

### Option A — Run/Debug with F5 (recommended)

- Press **F5** (or go to **Run → Start Debugging**).
- VS Code uses the included `.vscode/launch.json` and starts the tracker —
  the **desktop window** (login dialog) opens.
- Log in with `admin` / `admin123` and click through the sidebar.
- **Run without debugging:** press **Ctrl+F5** (Windows/Linux) or
  **Cmd+F5** (macOS).
- A second launch configuration, **"Run Self-Test (27 checks)"**, runs the
  built-in verification suite with console output in the integrated terminal:
  pick it from the Run and Debug panel (`Ctrl+Shift+D`) and press F5.

### Option B — Integrated terminal (build script)

- Open a terminal in VS Code: **Terminal → New Terminal** (`Ctrl+~`).
- Linux/macOS: `./run.sh`   |   Windows: `run.bat`
- The script compiles everything into `out/` and starts the app.

### Option C — Manual compile and run

```bash
# in the integrated terminal, from the project root
javac -d out $(find src -name '*.java')     # Windows PowerShell:
                                            #   javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out com.sit.tracker.Main
```

---

## 4. What you should see

The **login dialog** ("Sign in — SIT Equipment Maintenance Tracker") with the
dark SIT brand header. Sign in as `admin` / `admin123` and the main window
opens: a dark navigation rail on the left (Dashboard, Assets, Fault Tickets,
Maintenance, Reports, Audit Log, Users) with your user card and a Log out
button, and the dashboard on the right showing statistic cards — including
**MTTR 40.0 h** from the seeded data.

Demo accounts: `admin/admin123`, `tech1/tech123`, `user1/user123` — log in as
different roles to see the navigation rail change (RBAC).

---

## 5. Troubleshooting

| Problem | Fix |
|---|---|
| "Java: Ready" never appears, or `mainClass not found` when pressing F5 | Run the command **Java: Clean Java Language Server Workspace** (Ctrl+Shift+P) and allow the reload. |
| F5 says `javac` not available / "requires JDK" | You installed only a JRE. Install a full JDK (see step 1a), then run **Java: Configure Java Runtime** to point VS Code at it. |
| F5 runs but no window appears | The app is a Swing **desktop** UI; check the taskbar for the window. On a headless machine (SSH without X / WSLg) no window can open — use `--selftest` there. |
| `run.sh` prints "Permission denied" | Run `chmod +x run.sh` once, or use `bash run.sh`. |
| Multiple JDKs installed | Pick the right one with the command **Java: Configure Java Runtime**. |

---

## 6. Project map (quick reference)

- `src/com/sit/tracker/Main.java` — entry point
- `src/com/sit/tracker/model/` — entities and enums
- `src/com/sit/tracker/auth/AccessControl.java` — the RBAC matrix
- `src/com/sit/tracker/service/` — business logic (tickets, maintenance, reports)
- `src/com/sit/tracker/ui/MainFrame.java` — the desktop window's navigation rail
- `src/com/sit/tracker/ui/Theme.java` — palette, fonts and component styles
- `src/com/sit/tracker/demo/DemoData.java` — seeded demo dataset
- `run.sh` / `run.bat` — build+run scripts
- `README.md` — full feature list, RBAC table and architecture notes
