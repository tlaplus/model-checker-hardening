import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent))
import regression
from regression import Checker, RegressionTest, preset_checkers, result_entry, status


class PresetTest(unittest.TestCase):
    def write(self, directory: Path, name: str, table: str) -> None:
        (directory / f"{name}.toml").write_text("[generic]\n" + table)

    def test_only_tlc_compatible_presets_without_prepare_are_checkers(self):
        with tempfile.TemporaryDirectory() as tmp:
            generic = Path(tmp)
            self.write(generic, "tool", 'compatibility = "tlc"\nexecutable = "bin/tool"\n'
                       'arguments = ["-config", "{config}", "{module}"]\nerrors = "nonzero"\n'
                       'files = ["bin/VERSION"]\nconfig_lines = ["CHECK_DEADLOCK FALSE"]\n')
            self.write(generic, "symbolic", 'compatibility = "apalache"\nexecutable = "x"\narguments = []\n')
            self.write(generic, "gpu", 'compatibility = "tlc"\nexecutable = "x"\narguments = []\nprepare = ["build"]\n')
            checkers = preset_checkers(generic)
        self.assertEqual(["tool"], [c.name for c in checkers])
        tool = checkers[0]
        self.assertTrue(tool.nonzero_errors)
        self.assertEqual(("CHECK_DEADLOCK FALSE",), tool.config_lines)
        self.assertEqual(["-config", "M.cfg", "M.tla"], tool.command("M", "M.cfg", Path("/w"))[1:])

    def test_a_section_the_test_sets_is_not_appended_again(self):
        config = "INIT Init\nNEXT Next\nCHECK_DEADLOCK FALSE\n"
        self.assertEqual([], regression.missing_config_lines(config, ("CHECK_DEADLOCK FALSE",)))
        self.assertEqual(["CHECK_DEADLOCK FALSE"], regression.missing_config_lines("INIT Init\n", ("CHECK_DEADLOCK FALSE",)))

    def test_revision_reads_the_commit_of_the_version_file(self):
        with tempfile.TemporaryDirectory() as tmp:
            version = Path(tmp) / "VERSION"
            version.write_text("tag v1.0\ncommit 0123456789abcdef0123\n")
            checker = Checker("tool", Path("tool"), (), version_file=version)
            self.assertEqual("0123456789ab", checker.revision())


class OutcomeTest(unittest.TestCase):
    exact = Checker("exact", Path("x"), ())
    nonzero = Checker("nonzero", Path("x"), (), nonzero_errors=True)

    def test_exact_comparison_merges_tlc_failure_classes(self):
        self.assertEqual(self.exact.outcome(75), self.exact.outcome(76))
        self.assertEqual(self.exact.outcome(150), self.exact.outcome(151))
        self.assertNotEqual(self.exact.outcome(12), self.exact.outcome(13))
        self.assertNotEqual(self.exact.outcome(75), self.exact.outcome(255))

    def test_nonzero_comparison_only_separates_success(self):
        self.assertEqual(self.nonzero.outcome(12), self.nonzero.outcome(255))
        self.assertNotEqual(self.nonzero.outcome(0), self.nonzero.outcome(75))

    def test_violation_compares_with_tlc_and_tlc_has_none(self):
        with mock.patch.object(Checker, "revision", return_value="r"):
            self.assertEqual({"revision": "r", "exit": 76, "violation": False}, result_entry(self.exact, 76, 75))
            self.assertTrue(result_entry(self.exact, 0, 75)["violation"])
            self.assertNotIn("violation", result_entry(Checker("tlc", Path("java"), ()), 75, 75))
            self.assertNotIn("violation", result_entry(self.exact, 0, None))

    def test_status_reports_new_same_and_changed(self):
        entry = {"revision": "r", "exit": 0, "violation": False}
        self.assertEqual("new", status(entry, None))
        self.assertEqual("same", status(entry, {"revision": "old", "exit": 0, "violation": False}))
        self.assertTrue(status(entry, {"exit": 75, "violation": True}).startswith("changed"))


class DiscoveryTest(unittest.TestCase):
    def test_tests_are_found_by_name_pattern_and_saved_in_place(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for name in ("tool-001-repro", "tool-001-v1", "other-002-repro"):
                directory = root / name.split("-")[0] / name
                directory.mkdir(parents=True)
                (directory / "test.yaml").write_text(
                    f"finding: {name[:-6]}\nvariant: x\nmodule: M\nconfig: M.cfg\n")
            with mock.patch.object(regression, "TESTS", root):
                self.assertEqual(["tool-001-repro", "tool-001-v1"],
                                 [t.name for t in regression.discover(["tool-001-*"])])
                test = regression.discover(["other-*"])[0]
            test.record("tlc", {"revision": "r", "exit": 0})
            test.save()
            self.assertEqual(0, RegressionTest.load(test.path).recorded("tlc")["exit"])

    def make(self, root: Path, name: str, module: str, tla: str, cfg: str) -> RegressionTest:
        directory = root / name
        directory.mkdir()
        (directory / f"{module}.tla").write_text(tla)
        (directory / f"{module}.cfg").write_text(cfg)
        (directory / "test.yaml").write_text(f"finding: f\nvariant: {name}\nmodule: {module}\nconfig: {module}.cfg\n")
        return RegressionTest.load(directory)

    def test_the_fingerprint_ignores_what_cannot_change_a_run(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            first = self.make(root, "a", "A", "---- MODULE A ----\nInit == TRUE\n\n====\n",
                              "INIT Init\nNEXT Next\n")
            second = self.make(root, "b", "B", "---- MODULE B ----   \nInit == TRUE\n====\n",
                               "NEXT Next\nCHECK_DEADLOCK FALSE\nINIT Init\n")
            third = self.make(root, "c", "C", "---- MODULE C ----\nInit == FALSE\n====\n",
                              "INIT Init\nNEXT Next\n")
            self.assertEqual(regression.fingerprint(first), regression.fingerprint(second))
            self.assertEqual([["a", "b"]], [[t.name for t in g] for g in regression.duplicates([first, second, third])])

    def test_the_suite_has_no_duplicate_tests(self):
        groups = regression.duplicates(regression.discover([]))
        self.assertEqual([], [[t.name for t in g] for g in groups],
                         "merge each group into one test and list the others under 'also'")

    def test_a_test_without_its_module_is_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            (Path(tmp) / "test.yaml").write_text("finding: f\nvariant: v1\nconfig: M.cfg\n")
            with self.assertRaises(regression.RegressionError):
                RegressionTest.load(Path(tmp))


if __name__ == "__main__":
    unittest.main()
