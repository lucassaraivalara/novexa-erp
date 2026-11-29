import hashlib
import importlib.util
import json
from pathlib import Path
import sys
import tempfile
import types
import unittest
from unittest.mock import patch


sys.modules.setdefault("fcntl", types.ModuleType("fcntl"))
MODULE_PATH = Path(__file__).with_name("backup_postgres.py")
SPEC = importlib.util.spec_from_file_location("backup_postgres", MODULE_PATH)
backup = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(backup)


class BackupRetentionTest(unittest.TestCase):
    def make_backups(self, directory, count=9):
        created = []
        for day in range(1, count + 1):
            name = f"novexa-postgres-202611{day:02d}T060000Z-{day:08x}.dump"
            path = directory / name
            content = f"synthetic-{day}".encode()
            path.write_bytes(content)
            path.with_suffix(".dump.json").write_text(json.dumps({
                "manager": backup.MANAGER,
                "validation": "archive-read-ok",
                "bytes": len(content),
                "sha256": hashlib.sha256(content).hexdigest(),
            }))
            created.append(path)
        return created

    def test_no_prune_preserves_every_synthetic_backup_and_sidecar(self):
        with tempfile.TemporaryDirectory() as temp:
            directory = Path(temp)
            created = self.make_backups(directory)
            before = {path.name for path in directory.iterdir()}
            with patch.object(backup, "prune", side_effect=AssertionError("prune called")):
                removed = backup.apply_retention(directory, no_prune=True)
            self.assertEqual(0, removed)
            self.assertEqual(before, {path.name for path in directory.iterdir()})
            for path in created:
                self.assertTrue(path.exists())
                self.assertTrue(path.with_suffix(".dump.json").exists())

    def test_regular_retention_removes_only_old_synthetic_dump_and_protects_baseline(self):
        with tempfile.TemporaryDirectory() as temp:
            directory = Path(temp)
            created = self.make_backups(directory)
            baseline = created[0]
            (directory / "recovery-baseline.json").write_text(json.dumps({
                "file": baseline.name,
                "sha256": hashlib.sha256(baseline.read_bytes()).hexdigest(),
                "restore": "passed",
            }))
            with patch.object(backup, "private", return_value=None):
                removed = backup.apply_retention(directory)
            self.assertEqual(1, removed)
            self.assertTrue(baseline.exists())
            self.assertFalse(created[1].exists())
            self.assertFalse(created[1].with_suffix(".dump.json").exists())
            self.assertTrue(all(path.exists() for path in created[2:]))


if __name__ == "__main__":
    unittest.main()
