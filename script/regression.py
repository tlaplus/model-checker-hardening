#!/usr/bin/env python3
"""Run the regression tests of regression-tests/ against TLC and the TLC-compatible checkers.

A test is a directory with the TLA+ modules and the configuration of one finding's reproduction
or variant row, and a test.yaml that records, per checker, the exit status, and lists the checkers
whose outcome differs from TLC's, the conformance violations (ADR 0036). The revisions the results
were recorded with are in regression-tests/checkers.yaml.
"""

from __future__ import annotations

import argparse
import fnmatch
import hashlib
import os
import re
import shutil
import subprocess
import sys
import tempfile
import tomllib
import zipfile
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field, replace
from pathlib import Path

try:
    import yaml
except ImportError:  # Report a useful error when the script runs.
    yaml = None

REPO = Path(__file__).resolve().parent.parent
TESTS = REPO / "regression-tests"
TEST_FILE = "test.yaml"
REVISIONS = TESTS / "checkers.yaml"
FINDINGS = REPO / "findings"
REFERENCE = "tlc"
TIMEOUT_EXIT = 124
# Modules the generic stage copies beside every generated module; tests may extend them.
LIBRARY_MODULES = (
    REPO / "src/main/resources/tla2sany/StandardModules/Apalache.tla",
    REPO / "src/main/resources/tla2sany/StandardModules/Variants.tla",
    REPO / "libraries/recursion/RecursionTLC.tla",
)
# TLC's main needs mailapi and Gson beside the staged tla2tools.jar; `make package` stages them.
TLC_CLASSPATH = ("target/tla2tools.jar", "target/mailapi.jar", "target/gson.jar")
# Exit statuses that FuzzTLA's failure classes treat as one: an evaluation error (TLC exits 76
# for one in an invariant) and a parse or semantic error.
SAME_CLASS = {76: 75, 151: 150}
ERROR_LINE = re.compile(r"\berror|violat|unsupported|panic|exception", re.I)
NO_ERROR_LINE = re.compile(r"no errors?\b|\b0 errors", re.I)


class RegressionError(Exception):
    """Raised when a test, a preset or a checker cannot be used."""


@dataclass(frozen=True)
class Checker:
    """TLC, or a TLC-compatible tool described by a preset in generic/ (ADR 0033)."""

    name: str
    executable: Path
    arguments: tuple[str, ...]
    config_lines: tuple[str, ...] = ()
    nonzero_errors: bool = False
    version_file: Path | None = None

    def available(self) -> bool:
        if self.name == REFERENCE:
            return all((REPO / p).is_file() for p in TLC_CLASSPATH)
        return self.executable.is_file() and os.access(self.executable, os.X_OK)

    def revision(self) -> str:
        if self.name == REFERENCE:
            return tlc_revision()
        if self.version_file is None or not self.version_file.is_file():
            return "unknown"
        lines = self.version_file.read_text().split()
        return lines[lines.index("commit") + 1][:12] if "commit" in lines else "unknown"

    def command(self, module: str, config: str, workdir: Path) -> list[str]:
        values = {"module": f"{module}.tla", "module_name": module, "config": config,
                  "dir": str(workdir), "cache": str(workdir / ".cache"), "workers": "1"}
        return [str(self.executable)] + [a.format(**values) for a in self.arguments]

    def outcome(self, code: int) -> int:
        """The class of an exit status, for comparison with TLC's."""
        if self.nonzero_errors:
            return min(code, 1)
        return SAME_CLASS.get(code, code)


def tlc_checker() -> Checker:
    classpath = os.pathsep.join(str(REPO / p) for p in TLC_CLASSPATH)
    return Checker(REFERENCE, Path(shutil.which("java") or "java"),
                   ("-XX:+UseParallelGC", "-cp", classpath, "tlc2.TLC", "-workers", "1", "-deadlock",
                    "-cleanup", "-metadir", "{dir}/.meta", "-config", "{config}", "{module_name}"))


def preset_checkers(generic: Path = REPO / "generic") -> list[Checker]:
    """The presets that follow TLC and need no prepare phase, such as a GPU build."""
    checkers = []
    for preset in sorted(generic.glob("*.toml")):
        table = tomllib.loads(preset.read_text()).get("generic", {})
        if table.get("compatibility") != "tlc" or table.get("prepare"):
            continue
        files = [preset.parent / f for f in table.get("files", [])]
        checkers.append(Checker(
            preset.stem, (preset.parent / table["executable"]).resolve(), tuple(table["arguments"]),
            tuple(table.get("config_lines", [])), table.get("errors") == "nonzero",
            next((f.resolve() for f in files if f.name == "VERSION"), None)))
    return checkers


def all_checkers() -> dict[str, Checker]:
    return {c.name: c for c in [tlc_checker(), *preset_checkers()]}


def tlc_revision() -> str:
    """The revision of the staged TLC, from the manifest of tla2tools.jar."""
    jar = REPO / TLC_CLASSPATH[0]
    if not jar.is_file():
        return "unknown"
    try:
        with zipfile.ZipFile(jar) as archive:
            for line in archive.read("META-INF/MANIFEST.MF").decode().splitlines():
                if line.startswith("X-Git-ShortRevision:"):
                    return line.split(":", 1)[1].strip()
    except (KeyError, OSError):
        pass
    return "unknown"


@dataclass
class RegressionTest:
    """One test directory and its test.yaml."""

    path: Path
    data: dict = field(default_factory=dict)

    @classmethod
    def load(cls, path: Path) -> RegressionTest:
        data = yaml.safe_load((path / TEST_FILE).read_text()) or {}
        for key in ("finding", "variant", "module", "config"):
            if key not in data:
                raise RegressionError(f"{path / TEST_FILE}: missing '{key}'")
        return cls(path, data)

    @property
    def name(self) -> str:
        return self.path.name

    @property
    def variants(self) -> list[str]:
        """The finding variants this test stands for: its own and those listed under `also`."""
        return [f"{self.data['finding']}-{self.data['variant']}", *(self.data.get("also") or [])]

    def recorded(self, checker: str) -> dict | None:
        exits = self.data.get("exit") or {}
        if checker not in exits:
            return None
        entry = {"exit": exits[checker]}
        if checker != REFERENCE:
            entry["violation"] = checker in (self.data.get("violations") or [])
        return entry

    def record(self, checker: str, result: dict) -> None:
        exits = self.data.pop("exit", None) or {}
        violations = set(self.data.pop("violations", None) or [])
        exits[checker] = result["exit"]
        if result.get("violation"):
            violations.add(checker)
        else:
            violations.discard(checker)
        self.data["exit"] = exits
        self.data["violations"] = [c for c in exits if c in violations]

    def save(self) -> None:
        text = yaml.safe_dump(self.data, sort_keys=False, allow_unicode=True, width=100,
                              default_flow_style=None)
        (self.path / TEST_FILE).write_text(text)


def load_revisions() -> dict[str, str]:
    return (yaml.safe_load(REVISIONS.read_text()) or {}) if REVISIONS.is_file() else {}


def save_revisions(revisions: dict[str, str]) -> None:
    REVISIONS.write_text("# The revisions of the checkers that the results in */*/test.yaml were recorded with.\n"
                         + yaml.safe_dump(revisions, sort_keys=False))


def fingerprint(test: RegressionTest) -> str:
    """A hash of the test's inputs that ignores what cannot change a run: the module's name,
    blank lines, trailing spaces, the order of configuration lines and `CHECK_DEADLOCK FALSE`,
    which -deadlock or the preset's config_lines already give."""
    module = test.data["module"]
    name = re.compile(rf"\b{re.escape(module)}\b")
    digest = hashlib.sha256()
    for source in sorted(p for p in test.path.iterdir() if p.name != TEST_FILE):
        text = name.sub("M", source.read_text())
        lines = [line.rstrip() for line in text.splitlines() if line.strip()]
        if source.suffix == ".cfg":
            lines = sorted(line.strip() for line in lines if line.strip() != "CHECK_DEADLOCK FALSE")
        digest.update(name.sub("M", source.name).encode() + b"\0" + "\n".join(lines).encode() + b"\0")
    return digest.hexdigest()


def duplicates(tests: list[RegressionTest]) -> list[list[RegressionTest]]:
    """Groups of tests whose inputs have the same fingerprint."""
    groups: dict[str, list[RegressionTest]] = {}
    for test in tests:
        groups.setdefault(fingerprint(test), []).append(test)
    return [group for group in groups.values() if len(group) > 1]


def matches(name: str, patterns: list[str]) -> bool:
    return not patterns or any(fnmatch.fnmatch(name, pattern) for pattern in patterns)


def discover(patterns: list[str]) -> list[RegressionTest]:
    """The tests whose name, or a finding variant they stand for under `also`, matches a pattern."""
    tests = [RegressionTest.load(p.parent) for p in sorted(TESTS.glob(f"*/*/{TEST_FILE}"))]
    return [t for t in tests if any(matches(v, patterns) for v in [t.name, *t.variants])]


def memory_wrapper(limit_mb: int) -> list[str]:
    """A systemd user scope that caps the run's memory, as the generic stage uses (ADR 0033 §9)."""
    if limit_mb <= 0 or shutil.which("systemd-run") is None:
        return []
    return ["systemd-run", "--user", "--scope", "--quiet", "-p", f"MemoryMax={limit_mb}M",
            "-p", "MemorySwapMax=0"]


def missing_config_lines(config: str, lines: tuple[str, ...]) -> list[str]:
    """The preset's configuration lines whose section the test's configuration does not set."""
    sections = {line.split()[0] for line in config.splitlines() if line.split()}
    return [line for line in lines if line.split() and line.split()[0] not in sections]


@dataclass(frozen=True)
class CheckerInput:
    """What a run checks: the files to copy into its directory, the module and the configuration."""

    sources: tuple[Path, ...]
    module: str
    config: str


@dataclass(frozen=True)
class Limits:
    """The time limit of a run in seconds and its memory limit in MB, 0 for none."""

    timeout: int
    memory_mb: int


def execute(checker: Checker, checked: CheckerInput, limits: Limits, keep_output: bool = False) -> tuple[int, str]:
    """Runs a checker in a fresh directory; returns its exit status and, if kept, its output."""
    with tempfile.TemporaryDirectory(prefix="regression.") as tmp:
        workdir = Path(tmp)
        for source in (*LIBRARY_MODULES, *checked.sources):
            shutil.copy(source, workdir)
        config = workdir / checked.config
        extra = missing_config_lines(config.read_text(), checker.config_lines)
        if extra:
            config.write_text(config.read_text().rstrip("\n") + "\n" + "\n".join(extra) + "\n")
        command = memory_wrapper(limits.memory_mb) + checker.command(checked.module, config.name, workdir)
        # A file rather than a pipe: a child that outlives a timeout would keep a pipe open.
        with tempfile.TemporaryFile() as output:
            sink = output if keep_output else subprocess.DEVNULL
            try:
                code = subprocess.run(command, cwd=workdir, stdout=sink, stderr=sink,
                                      timeout=limits.timeout).returncode
            except subprocess.TimeoutExpired:
                code = TIMEOUT_EXIT
            output.seek(0)
            text = output.read().decode(errors="replace")
        return (code if code >= 0 else 128 - code), text


def run(checker: Checker, test: RegressionTest, timeout: int, limit_mb: int) -> int:
    """Runs one test on one checker and returns its exit status."""
    sources = tuple(source for source in test.path.iterdir() if source.name != TEST_FILE)
    checked = CheckerInput(sources, test.data["module"], test.data["config"])
    return execute(checker, checked, Limits(test.data.get("timeout", timeout), limit_mb))[0]


def first_error(output: str) -> str:
    """The first line of a checker's output that reports an error or a violation, with the next line
    when it only announces one."""
    lines = [line.strip() for line in output.splitlines() if line.strip()]
    for index, line in enumerate(lines):
        if ERROR_LINE.search(line) and not NO_ERROR_LINE.search(line):
            following = lines[index + 1:index + 2] if line.endswith(":") else []
            return " ".join([line, *following])
    return ""


def probe(module: Path, config: Path, checkers: list[Checker], limits: Limits) -> list[str]:
    """Runs a module outside the suite, with the modules beside it, on TLC and the checkers. One line
    per checker: the exit status, the comparison with TLC, and the first error it reports."""
    sources = (*module.parent.glob("*.tla"), config)
    checked = CheckerInput(sources, module.stem, config.name)
    lines, reference = [], None
    for checker in sorted(checkers, key=lambda c: c.name != REFERENCE):
        code, output = execute(checker, checked, limits, keep_output=True)
        if checker.name == REFERENCE:
            reference = code
        lines.append(f"{checker.name:11} exit {code:<4} {verdict(checker, result_entry(checker, code, reference)):10}"
                     f" {first_error(output)[:200]}".rstrip())
    return lines


def result_entry(checker: Checker, code: int, reference: int | None) -> dict:
    entry = {"revision": checker.revision(), "exit": code}
    if checker.name != REFERENCE and reference is not None:
        entry["violation"] = checker.outcome(code) != checker.outcome(reference)
    return entry


def evaluate(test: RegressionTest, checkers: list[Checker], timeout: int, limit_mb: int) -> list[tuple]:
    """Runs a test on the checkers; TLC first, whose fresh exit status is the reference."""
    rows = []
    reference = (test.recorded(REFERENCE) or {}).get("exit")
    for checker in sorted(checkers, key=lambda c: c.name != REFERENCE):
        code = run(checker, test, timeout, limit_mb)
        if checker.name == REFERENCE:
            reference = code
        entry = result_entry(checker, code, reference)
        before = test.recorded(checker.name)
        rows.append((test, checker, entry, before))
    return rows


def finding_state(finding: str) -> str:
    """The `state` of a finding's front matter, or '?' when the document is missing."""
    document = next(FINDINGS.glob(f"*/{finding}.md"), None)
    if document is None:
        return "?"
    match = re.search(r"^state:\s*(\w+)", document.read_text(), re.M)
    return match.group(1) if match else "?"


def summary(tests: list[RegressionTest], checkers: list[str], patterns: list[str] | None = None) -> list[str]:
    """Violations per checker and per finding, from the records; flags a finding whose own
    checker disagrees with its state: open without a violation, or closed with one. With
    patterns, only the finding variants that match count."""
    revisions = load_revisions()
    lines = [f"{'checker':12} {'tests':>5} {'violations':>10}  revision"]
    for checker in checkers:
        recorded = [t for t in tests if t.recorded(checker)]
        count = "-" if checker == REFERENCE else str(sum(t.recorded(checker)["violation"] for t in recorded))
        lines.append(f"{checker:12} {len(recorded):5} {count:>10}  {revisions.get(checker, '?')}")
    variants: dict[str, int] = {}
    violating: dict[str, dict[str, int]] = {}
    for test in tests:
        for variant in test.variants:
            if not matches(variant, patterns or []):
                continue
            finding = variant.rsplit("-", 1)[0]
            variants[finding] = variants.get(finding, 0) + 1
            counts = violating.setdefault(finding, {})
            for checker in checkers:
                if (test.recorded(checker) or {}).get("violation"):
                    counts[checker] = counts.get(checker, 0) + 1
    lines += ["", f"{'finding':16} {'state':7} {'variants':>8}  violations"]
    for finding in sorted(variants):
        counts = violating[finding]
        state, own = finding_state(finding), finding.rsplit("-", 1)[0]
        flag = ""
        if own in checkers and own != REFERENCE and state == "open" and not counts.get(own):
            flag = f"  ! open, but {own} shows no violation"
        elif own in checkers and state == "closed" and counts.get(own):
            flag = f"  ! closed, but {own} still violates"
        text = ", ".join(f"{c} {n}" for c, n in counts.items()) or "none"
        lines.append(f"{finding:16} {state:7} {variants[finding]:8}  {text}{flag}")
    return lines


def verdict(checker: Checker, entry: dict) -> str:
    if checker.name == REFERENCE:
        return "reference"
    if "violation" not in entry:
        return "unknown"
    return "violation" if entry["violation"] else "conforms"


def status(entry: dict, before: dict | None) -> str:
    if before is None:
        return "new"
    same = before.get("exit") == entry["exit"] and before.get("violation") == entry.get("violation")
    return "same" if same else f"changed (was exit {before.get('exit')})"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--checker", action="append", default=[],
                        help="checker to run (tlc or a preset name in generic/); repeatable; default: all available")
    parser.add_argument("--test", action="append", default=[], help="test name or glob, such as 'tlx-018-*'; repeatable")
    parser.add_argument("--probe", type=Path, metavar="M.tla",
                        help="run this module, outside the suite, on TLC and the checkers, and record nothing")
    parser.add_argument("--config", type=Path, metavar="M.cfg",
                        help="the configuration for --probe (default: the module's name with .cfg)")
    parser.add_argument("--binary", action="append", default=[], metavar="NAME=PATH",
                        help="run this executable for a checker, such as a build of its upstream head; repeatable")
    parser.add_argument("--record", action="store_true", help="write the results into each test.yaml")
    parser.add_argument("--jobs", type=int, default=4, help="tests run in parallel (default 4)")
    parser.add_argument("--timeout", type=int, default=120, help="seconds per run unless test.yaml sets one (default 120)")
    parser.add_argument("--memory-limit", type=int, default=8192, metavar="MB",
                        help="memory limit per run through systemd-run; 0 for none (default 8192)")
    parser.add_argument("--list", action="store_true", help="list the checkers and their availability, and exit")
    parser.add_argument("--duplicates", action="store_true", help="list tests with the same inputs, and exit")
    parser.add_argument("--summary", action="store_true",
                        help="print the recorded violations per checker and per finding, and exit")
    args = parser.parse_args(argv)
    if yaml is None:
        print("regression: reading test.yaml requires PyYAML; install script/requirements.txt", file=sys.stderr)
        return 2
    if args.duplicates:
        groups = duplicates(discover(args.test))
        for group in groups:
            print(" ".join(test.name for test in group))
        return 1 if groups else 0
    checkers = all_checkers()
    if args.summary:
        print("\n".join(summary(discover(args.test), args.checker or list(checkers), args.test)))
        return 0
    if args.list:
        for c in checkers.values():
            print(f"{c.name:12} {'available' if c.available() else 'missing':10} {c.revision()}")
        return 0
    if args.binary and args.record:
        print("regression: --binary runs builds other than the staged ones, whose results are not recorded",
              file=sys.stderr)
        return 2
    for name, _, path in (binary.partition("=") for binary in args.binary):
        if name == REFERENCE or name not in checkers or not path:
            print(f"regression: --binary needs NAME=PATH with a checker of generic/, not '{name}={path}'",
                  file=sys.stderr)
            return 2
        checkers[name] = replace(checkers[name], executable=Path(path).resolve(), version_file=None)
    unknown = [n for n in args.checker if n not in checkers]
    if unknown:
        print(f"regression: unknown checker {', '.join(unknown)}; choose from {', '.join(checkers)}", file=sys.stderr)
        return 2
    selected = [checkers[n] for n in args.checker] or [c for c in checkers.values() if c.available()]
    missing = [c.name for c in selected if not c.available()]
    if missing:
        print(f"regression: not built: {', '.join(missing)} (see docs/manual/regression-tests.md)", file=sys.stderr)
        return 2
    if args.probe:
        config = args.config or args.probe.with_suffix(".cfg")
        absent = [str(path) for path in (args.probe, config) if not path.is_file()]
        if absent:
            print(f"regression: no such file: {', '.join(absent)}", file=sys.stderr)
            return 2
        reference = [] if any(c.name == REFERENCE for c in selected) else [checkers[REFERENCE]]
        print("\n".join(probe(args.probe, config, reference + selected, Limits(args.timeout, args.memory_limit))))
        return 0
    tests = discover(args.test)
    revisions = load_revisions()
    with ThreadPoolExecutor(max_workers=max(1, args.jobs)) as pool:
        results = list(pool.map(lambda t: evaluate(t, selected, args.timeout, args.memory_limit), tests))
    changed = 0
    for rows in results:
        for test, checker, entry, before in rows:
            state = status(entry, before)
            changed += state != "same"
            print(f"{test.name:32} {checker.name:11} exit {entry['exit']:<4} {verdict(checker, entry):10} {state}")
            if args.record:
                test.record(checker.name, entry)
        if args.record and rows:
            rows[0][0].save()
    if args.record:
        changed_revisions = {c.name: c.revision() for c in selected if revisions.get(c.name) != c.revision()}
        if changed_revisions and args.test:
            print(f"regression: {', '.join(changed_revisions)} changed revision; record all tests so that "
                  f"{REVISIONS.name} holds for every result", file=sys.stderr)
        save_revisions({**revisions, **{c.name: c.revision() for c in selected}})
    print(f"{len(tests)} tests, {sum(map(len, results))} runs, {changed} differ from test.yaml", file=sys.stderr)
    return 0 if args.record or changed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
