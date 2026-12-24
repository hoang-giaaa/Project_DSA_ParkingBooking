# Repository organization

The Git repository is `Project_DSA_ParkingBooking/`. Launch commands now run from
that folder directly; the former `Parking-Booking-System/` wrapper was removed.
Java packages and the relative paths inside `backend/` remain unchanged.

## What belongs in Git

| Material | Location | Reason |
| --- | --- | --- |
| Java source and tests | `backend/src/`, `backend/tests/` | Application and correctness checks |
| Dataset generation and plotting | `backend/benchmark/` | Reproduce experiments |
| Database scripts and config template | `database/` | Reproduce setup without publishing credentials |
| Current setup and defense instructions | `docs/` | One documentation entry point |
| Course brief and planning | `docs/assignment/`, `docs/planning/` | Requirements and project history |
| Test spreadsheets and evidence | `docs/testing/` | Preserve existing verification records |
| Final submission | `report/final-report.docx`, `report/final-report.pdf` | Clearly distinguish the submitted report |
| Author chapter notes | `report/notes/` | Supporting explanation and authorship records |
| Saved benchmark evidence | `report/benchmark/` | Keep inputs/results cited by the report |
| Report figures | `report/screenshots/` | Keep referenced images with the report |
| Runtime helpers and CI | `scripts/`, `.github/workflows/` | Keep local and CI commands consistent |

The original stress-test CSVs are about 8 MB combined. They are retained because
they are evidence inputs, not incidental generated output. No JDBC binaries,
virtual environment, passwords or compiled classes are included.

## Local-only material

- `bin/`: generated classes, new datasets and benchmark runs; safe to regenerate.
- `.venv/`: local Python packages; install from `requirements.txt` on another machine.
- `lib/*.jar`: locally installed MySQL JDBC driver.
- `.java-home`: the JDK path on one machine.
- `db.properties`: local MySQL connection details.

Old report versions, alternative planning copies, report-building scripts and
previous build output were moved to the sibling `_local-archive/`, outside this
repository. The separate `review-pr3-3fd7e810/` repository remains outside the main
repository at its original location. Neither sibling is part of a push from here.

The original report binary and testing evidence were moved without editing their
contents. Historical notes are retained as historical material; use the root
README for the current structure and commands.

## Before a push

From the repository root:

```powershell
.\start.cmd -Test
python -m unittest discover -s backend/tests -p 'test_*.py' -v
git status --short
git add -A
git diff --cached --stat
git diff --cached --check
```

Git can show deletions at old paths and additions at new paths before staging;
after `git add -A`, unchanged moved files are normally displayed as renames.
Review the staged files and then create your commit. This cleanup does not create
a commit or push to GitHub.
