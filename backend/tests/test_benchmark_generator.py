"""Exercise the real CSV generator without Java, MySQL or extra packages."""
import csv
from datetime import datetime
from pathlib import Path
import subprocess
import sys
import unittest
from contextlib import contextmanager
from uuid import uuid4

GENERATOR = Path(__file__).resolve().parents[1] / "benchmark/generate_benchmark_requests.py"


class BenchmarkGeneratorTests(unittest.TestCase):
    @contextmanager
    def temporary_directory(self):
        output = Path(__file__).resolve().parents[2] / "bin"
        output.mkdir(exist_ok=True)
        directory = output / ("generator-test-" + uuid4().hex)
        directory.mkdir()
        try:
            yield directory
        finally:
            for path in directory.iterdir():
                path.unlink()
            directory.rmdir()

    def generate(self, destination, *options):
        return subprocess.run(
            [sys.executable, str(GENERATOR), str(destination), *options],
            capture_output=True, text=True, timeout=15,
        )

    def test_profiles_are_reproducible_and_have_valid_intervals(self):
        with self.temporary_directory() as directory:
            for profile in ("off-peak", "peak"):
                first = Path(directory) / f"{profile}-first.csv"
                second = Path(directory) / f"{profile}-second.csv"
                for path in (first, second):
                    result = self.generate(path, "--count", "1000", "--seed", "42", "--profile", profile)
                    self.assertEqual(0, result.returncode, result.stderr)
                self.assertEqual(first.read_bytes(), second.read_bytes())
                with first.open(encoding="utf-8", newline="") as source:
                    rows = list(csv.DictReader(source))
                self.assertEqual(1000, len(rows))
                self.assertEqual(1000, len({row["request_id"] for row in rows}))
                for row in rows:
                    self.assertLess(datetime.fromisoformat(row["start_time"]),
                                    datetime.fromisoformat(row["end_time"]))

    def test_nonpositive_count_does_not_create_output(self):
        with self.temporary_directory() as directory:
            output = Path(directory) / "invalid.csv"
            self.assertNotEqual(0, self.generate(output, "--count", "0").returncode)
            self.assertFalse(output.exists())

    def test_existing_output_is_preserved(self):
        with self.temporary_directory() as directory:
            output = Path(directory) / "existing.csv"
            output.write_text("keep this evidence", encoding="utf-8")
            self.assertNotEqual(0, self.generate(output, "--count", "1").returncode)
            self.assertEqual("keep this evidence", output.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
