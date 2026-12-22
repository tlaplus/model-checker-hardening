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


class ProbeTest(unittest.TestCase):
    """Checkers here are shell scripts that see the files of their run directory."""

    def checker(self, root: Path, name: str, script: str, **options) -> Checker:
        path = root / name
        path.write_text("#!/bin/sh\n" + script)
        path.chmod(0o755)
        return Checker(name, path, ("{module}", "{config}"), **options)

    def probe(self, root: Path, checkers: list[Checker], timeout: int = 20) -> list[str]:
        (root / "M.tla").write_text("---- MODULE M ----\n====\n")
        (root / "N.tla").write_text("---- MODULE N ----\n====\n")
        (root / "run1.cfg").write_text("INIT Init\n")
        return regression.probe(root / "M.tla", root / "run1.cfg", checkers, regression.Limits(timeout, 0))

    def test_a_probe_compares_with_tlc_and_shows_the_first_error(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            lines = self.probe(root, [
                self.checker(root, "tool", "echo 'No error has been found.'\n"),
                self.checker(root, "tlc", "echo 'Error: Evaluating Inv failed:'; echo 'the reason'; exit 75\n")])
        self.assertEqual(["tlc", "exit", "75", "reference"], lines[0].split()[:4])
        self.assertTrue(lines[0].endswith("Error: Evaluating Inv failed: the reason"), lines[0])
        self.assertEqual("tool        exit 0    violation", lines[1])

    def test_a_probe_gets_the_modules_beside_it_and_the_configuration_lines(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            script = 'test -f N.tla && test -f Variants.tla && test "$2" = run1.cfg && grep -q FALSE "$2"\n'
            lines = self.probe(root, [self.checker(root, "tlc", "exit 0\n"),
                                      self.checker(root, "tool", script, config_lines=("CHECK_DEADLOCK FALSE",))])
            self.assertEqual("INIT Init\n", (root / "run1.cfg").read_text())
        self.assertIn("exit 0    conforms", lines[1])

    def test_a_run_past_the_time_limit_exits_124(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            lines = self.probe(root, [self.checker(root, "tlc", "exec sleep 30\n")], timeout=1)
        self.assertIn("exit 124", lines[0])

    def test_another_binary_is_never_recorded(self):
        with mock.patch.object(sys, "stderr"):
            self.assertEqual(2, regression.main(["--binary", "tlx=/x", "--record"]))
            self.assertEqual(2, regression.main(["--binary", "tlc=/x"]))
            self.assertEqual(2, regression.main(["--binary", "tlx"]))


class DiscoveryTest(unittest.TestCase):
    def test_tests_are_found_by_name_pattern_and_saved_in_place(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for name in ("tool-001-repro", "tool-001-v1", "other-002-repro"):
                directory = root / name.split("-")[0] / name
                directory.mkdir(parents=True)
                (directory / "test.yaml").write_text(
                    f"finding: {name[:-6]}\nvariant: x\nmodule: M\nconfig: M.cfg\n")
            (root / "other" / "other-002-repro" / "test.yaml").write_text(
                "finding: other-002\nvariant: repro\nmodule: M\nconfig: M.cfg\nalso: [tool-003-v2]\n")
            with mock.patch.object(regression, "TESTS", root):
                self.assertEqual(["tool-001-repro", "tool-001-v1"],
                                 [t.name for t in regression.discover(["tool-001-*"])])
                self.assertEqual(["other-002-repro"], [t.name for t in regression.discover(["tool-003-*"])])
                test = regression.discover(["other-*"])[0]
            test.record("tlc", {"revision": "r", "exit": 0})
            test.save()
            self.assertEqual(0, RegressionTest.load(test.path).recorded("tlc")["exit"])

    def test_results_are_saved_compactly_and_read_back(self):
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            (directory / "test.yaml").write_text("finding: tool-001\nvariant: repro\nmodule: M\nconfig: M.cfg\n"
                                                 "also: [other-002-v1]\n")
            test = RegressionTest.load(directory)
            test.record("tlc", {"revision": "r", "exit": 0})
            test.record("tool", {"revision": "r", "exit": 75, "violation": True})
            test.record("other", {"revision": "r", "exit": 0, "violation": False})
            test.save()
            text = (directory / "test.yaml").read_text()
            self.assertIn("exit: {tlc: 0, tool: 75, other: 0}", text)
            self.assertIn("violations: [tool]", text)
            self.assertNotIn("revision", text)
            again = RegressionTest.load(directory)
            self.assertEqual({"exit": 75, "violation": True}, again.recorded("tool"))
            self.assertEqual({"exit": 0}, again.recorded("tlc"))
            self.assertIsNone(again.recorded("missing"))
            self.assertEqual(["tool-001-repro", "other-002-v1"], again.variants)
            again.record("tool", {"revision": "r", "exit": 0, "violation": False})
            self.assertEqual([], again.data["violations"])

    def test_the_summary_counts_violations_and_flags_states(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "findings/tool").mkdir(parents=True)
            (root / "findings/tool/tool-001.md").write_text("---\nstate: closed\n---\n")
            (root / "findings/tool/tool-002.md").write_text("---\nstate: open\n---\n")
            test = RegressionTest(root, {"finding": "tool-001", "variant": "repro", "module": "M",
                                         "config": "M.cfg", "also": ["tool-002-v1"]})
            test.record("tlc", {"exit": 0})
            test.record("tool", {"exit": 75, "violation": True})
            with mock.patch.object(regression, "FINDINGS", root / "findings"), \
                    mock.patch.object(regression, "REVISIONS", root / "checkers.yaml"):
                lines = regression.summary([test], ["tlc", "tool"])
        self.assertTrue(any(line.split()[:3] == ["tool", "1", "1"] for line in lines))
        flagged = [line for line in lines if "!" in line]
        self.assertEqual(1, len(flagged))
        self.assertIn("closed, but tool still violates", flagged[0])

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
