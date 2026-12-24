"""Verify dangerous/ambiguous launch combinations fail before build or DB access."""
from pathlib import Path
import subprocess
import unittest

LAUNCHER = Path(__file__).resolve().parents[2] / "run.ps1"


class LauncherTests(unittest.TestCase):
    def test_invalid_modes_fail_with_explanation(self):
        cases = (
            (["-BuildOnly", "-Test"], "Choose one mode"),
            (["-FullSort"], "requires -Benchmark"),
            (["-IntegrationTest", "All"], "isolated demo database"),
            (["-DemoDatabase"], "requires -IntegrationTest"),
        )
        for arguments, message in cases:
            with self.subTest(arguments=arguments):
                result = subprocess.run(
                    ["powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                     "-File", str(LAUNCHER), *arguments],
                    capture_output=True, text=True, timeout=20,
                )
                self.assertNotEqual(0, result.returncode)
                self.assertIn(message, " ".join((result.stdout + result.stderr).split()))


if __name__ == "__main__":
    unittest.main()
