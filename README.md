# Smart Parking Booking and Optimization System

A Java Swing course project for time-window parking reservations, bay allocation,
parking operations and algorithm visualization. Customers reserve compatible bays;
administrators manage bays, vehicle visits and finalized fees. A separate demo
compares A* and Dijkstra on a directed weighted map.

**Course:** Data Structures and Algorithms · **Team:** Lữ Gia Hoàng and Nguyễn Nhựt Huy

## Start here

- [Setup and commands](docs/setup.md)
- [Database initialization](database/README.md)
- [Study and defense guide](docs/DEFENSE_GUIDE.md)
- [Final technical report — PDF](report/final-report.pdf)
- [Editable report — Word](report/final-report.docx)
- [Documentation index](docs/README.md)

## Repository layout

```text
Project_DSA_ParkingBooking/
├── backend/
│   ├── src/                 # Java: models, DAO, services, Swing, DSA and benchmark
│   ├── tests/               # Java suites and Python tooling tests
│   └── benchmark/           # Python dataset generator and plotting tool
├── database/                # Schema, seeds, migrations, checks and JDBC template
├── docs/
│   ├── assignment/          # Course project brief
│   ├── planning/            # Implementation plan and application flow
│   ├── testing/             # Test cases, results and evidence
│   ├── setup.md
│   └── DEFENSE_GUIDE.md
├── report/
│   ├── final-report.docx
│   ├── final-report.pdf
│   ├── notes/               # Supporting chapters by each author
│   ├── benchmark/           # Saved report measurements and original datasets
│   └── screenshots/         # Figures used in the supporting chapters
├── scripts/                 # Runtime discovery helpers
├── lib/                     # JDBC installation note; driver stays local
├── .github/workflows/       # Windows CI for tests independent of MySQL
├── requirements.txt         # Optional chart dependency
├── run.ps1
└── start.cmd
```

Generated `bin/`, local `.venv/`, `.java-home` and `db.properties` are ignored.
The Git repository is this folder; there is no extra application wrapper to enter.

## Quick start on Windows

Requirements: a working **JDK 17+**. Python 3 is needed for benchmark generation;
MySQL 8.4 and Connector/J 8.4.0 are needed for database workflows.

Run from the repository root:

```powershell
.\start.cmd -Check
.\start.cmd -Test
.\start.cmd -Demo
```

`-Test` runs four Java suites without MySQL. `-Demo` opens the separate routing
visualization. `-Check` also reports local JDBC/configuration prerequisites and
returns a nonzero status when those are missing; it does not initialize a database.

For the full application, follow [the database guide](database/README.md), place
Connector/J in `lib/`, then create and edit your local configuration:

```powershell
# Only copy if db.properties does not already exist.
Copy-Item database/db.properties.example db.properties
.\start.cmd -CheckDatabase
.\start.cmd
```

SQL scripts `01` and `02` reset database/data. Use an isolated demo database and
the documented script order. Both customers and administrators enter through login.

If Java on PATH is broken, set `JAVA_HOME` to a working JDK or put its directory
path in a local `.java-home` file. Do not commit credentials or machine-specific paths.

## Find a feature in the code

All Java paths below are relative to `backend/src/`.

| Feature | Entry point | Main algorithm or persistence |
| --- | --- | --- |
| Registration and login | `service/AuthService.java` | `dao/UserDAO.java` |
| Availability, reservation and cancellation | `service/BookingService.java` | `dsa/BookingIntervalTree.java`, `dao/BookingDAO.java` |
| Recommended bay | `BookingService.preview` | `dsa/CustomHashMap.java`, `dsa/SlotMinHeap.java` |
| Lot prefix suggestions | `service/ParkingManagerService.java` | `dsa/ParkingTrie.java` |
| Check-in and check-out | `parkingbookingsystem/CheckInOutPanel.java` | `dao/ParkingOperationsDAO.java` |
| Revenue sorting | `parkingbookingsystem/StatisticsPanel.java` | `dsa/SortingAlgorithms.java` |
| A* and Dijkstra | `parkingbookingsystem/RouteDemoFrame.java` | `dsa/Pathfinder.java`, `dsa/ParkingGraph.java` |

The algorithms operate on data read into memory. A final booking transaction locks
and rechecks the authoritative bay before writing. Reading a heap root is O(1)
after O(M) construction; this is not the complexity of the whole booking request.

## Tests and benchmarks

```powershell
.\start.cmd -Test
python -m unittest discover -s backend/tests -p 'test_*.py' -v
.\start.cmd -Benchmark
```

New benchmark runs write to unique folders under `bin/`. The saved measurements
used by the final report stay in [report/benchmark](report/benchmark/README.md).
To plot a new result, install `requirements.txt` in your Python environment and run:

```powershell
python -m pip install -r requirements.txt
python backend/benchmark/plot_results.py 'bin/benchmark-ID/results.csv'
```

Integration tests write records and include Swing checks. Only run them on a
configured, isolated demo database in a desktop session:

```powershell
.\start.cmd -IntegrationTest All -DemoDatabase
```

The final report distinguishes historical MySQL integration evidence from tests
repeated on the final source revision. See [the review notes](docs/REVIEW_AND_FIXES.md).
