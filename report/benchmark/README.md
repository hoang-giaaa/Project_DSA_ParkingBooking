# Saved benchmark evidence

This directory contains the reference measurements used by the technical report.
It is intentionally versioned; it is not the output directory for new runs.

| Path | Purpose |
| --- | --- |
| `results.csv` | Integrated reference run: two profiles, five input sizes, 90 rows |
| `benchmark-off-peak.png` | Original reference figure for off-peak measurements |
| `benchmark-peak.png` | Original reference figure for peak measurements |
| `huy-original/*.csv` | Original independent sorting, trie and stress-test results |
| `huy-original/datasets/` | Original stress-test inputs needed to inspect those results |

The final report embeds charts redrawn from the same reference CSV, with the
sorting panel labeled for the generated requests actually measured. Author notes
may retain the older figures above. Do not overwrite the saved CSV with a new run.

Run `./start.cmd -Benchmark` from the repository root. New CSVs and generated plots
belong under ignored `bin/benchmark-.../`. Report preparation renders, Python
environments, compiled classes and ad-hoc exports do not belong in this directory.
