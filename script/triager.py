#!/usr/bin/env python3
"""Classify corpus crashes, checker failures and aggregator failures by conservative signatures."""

from __future__ import annotations

import argparse
import csv
import os
import re
import sys
import tempfile
from dataclasses import dataclass
from enum import Enum
from pathlib import Path
from typing import Any, Pattern, Sequence

try:
    import cbor2
except ImportError:  # Report a useful error when aggregator triage needs it.
    cbor2 = None
    CBOR_READ_ERRORS = (OSError,)
else:
    CBOR_READ_ERRORS = (OSError, cbor2.CBORDecodeError)


class TriageError(Exception):
    """Raised when crash evidence or the signature catalog is invalid."""


class Tool(Enum):
    """The program whose diagnostics a signature reads."""

    PARSER = "parser"
    TLC = "tlc"
    APALACHE = "apalache"
    # The generic checker of ADR 0033, such as Manyan.
    GENERIC = "generic"


class Checker(Enum):
    """A checker stage, keyed by its name in the envelope's stages map.

    TLC-n is TLC with more workers (ADR 0018): it prints TLC's diagnostics, so
    TLC's signatures apply to it.
    """

    TLC = ("tlc", Tool.TLC)
    TLCN = ("tlcn", Tool.TLC)
    APALACHE = ("apalache", Tool.APALACHE)
    GENERIC = ("generic", Tool.GENERIC)

    def __new__(cls, stage: str, tool: Tool) -> Checker:
        member = object.__new__(cls)
        member._value_ = stage
        member.tool = tool
        return member


class CrashKind(Enum):
    PARSER = ("01parser-crash", Tool.PARSER)
    TLC = ("02tlc-crash", Tool.TLC)
    TLCN = ("02tlcn-crash", Tool.TLC)
    APALACHE = ("02apa-crash", Tool.APALACHE)
    GENERIC = ("02gen-crash", Tool.GENERIC)

    def __new__(cls, directory: str, tool: Tool) -> CrashKind:
        member = object.__new__(cls)
        member._value_ = directory
        member.tool = tool
        return member

    @property
    def report_name(self) -> str:
        return f"{self.value}-triage.csv"


class FailKind(Enum):
    """A checker's fail directory.

    The aggregator collects a fail once every checker has a result, so an entry
    stays here only while another checker is pending or after it crashed on the
    same input. The failing checker's diagnostic is classified like a deviation.
    """

    TLC = ("02tlc-fail", Checker.TLC)
    TLCN = ("02tlcn-fail", Checker.TLCN)
    APALACHE = ("02apa-fail", Checker.APALACHE)
    GENERIC = ("02gen-fail", Checker.GENERIC)

    def __new__(cls, directory: str, checker: Checker) -> FailKind:
        member = object.__new__(cls)
        member._value_ = directory
        member.checker = checker
        return member

    @property
    def report_name(self) -> str:
        return f"{self.value}-triage.csv"


@dataclass(frozen=True)
class PatternSet:
    required: tuple[Pattern[str], ...]

    def matches(self, diagnostic: str) -> bool:
        return all(pattern.search(diagnostic) is not None for pattern in self.required)


class Ending(Enum):
    """How the tool run whose diagnostic a crash signature reads ended (ADR 0021).

    A signature reads one kind of run only. A timeout's diagnostic holds the stacks
    of the tool's working threads and the output the tool had printed by then, so a
    signature for a completed run, which reads the tool's final error, must not
    match the truncated output of a timeout.
    """

    # The tool returned a verdict, threw, or ended its JVM.
    COMPLETED = "completed"
    # The harness stopped the worker at its stage's deadline.
    TIMEOUT = "timeout"


@dataclass(frozen=True)
class FindingSignature:
    finding_file: str
    tool: Tool
    alternatives: tuple[PatternSet, ...]
    ending: Ending = Ending.COMPLETED

    def matches(self, diagnostic: str) -> bool:
        return any(alternative.matches(diagnostic) for alternative in self.alternatives)


@dataclass(frozen=True)
class CheckerResult:
    verdict: str
    code: int | None
    detail: str | None
    # metrics.distinctStates of a completed search (metrics.phase "complete"),
    # the size of the reachable state space (ADR 0019); None otherwise.
    reachable_states: int | None = None


# The other checkers' completed verdicts. A documented conformance class is
# fixed by the failing checker's diagnostic, not by whether the other checker's
# completed run reported no violation ("pass") or a counterexample: both are
# completions, and the aggregator records the fail/pass and fail/counterexample
# pairs alike as a deviation. "fail" and "crashed" on the other side are a
# separate, unclassified event (and "crashed" never reaches here).
OTHER_CHECKER_COMPLETED = frozenset(("pass", "counterexample"))


@dataclass(frozen=True)
class AggregatorSignature:
    """A documented deviation of one tool from the checkers of the other tools.

    Every checker of the failing tool (TLC and TLC-n alike) must fail with a
    matching diagnostic, and every checker of another tool must complete.
    Generic results do not identify their checker by tool or version. A matching
    diagnostic alone does not establish that a generic failure is a TLC limit.
    """

    issue_file: str
    failed_tool: Tool
    code: int
    alternatives: tuple[PatternSet, ...]

    def matches(self, results: dict[Checker, CheckerResult]) -> bool:
        failed = [result for checker, result in results.items() if checker.tool is self.failed_tool]
        others = [result for checker, result in results.items() if checker.tool is not self.failed_tool]
        return (
            bool(failed)
            and bool(others)
            and all(self.explains(result) for result in failed)
            and all(result.verdict in OTHER_CHECKER_COMPLETED for result in others)
        )

    def explains(self, result: CheckerResult) -> bool:
        return (
            result.verdict == "fail"
            and result.code == self.code
            and result.detail is not None
            and any(alternative.matches(result.detail) for alternative in self.alternatives)
        )


def all_of(*patterns: str) -> PatternSet:
    return PatternSet(tuple(re.compile(pattern, re.MULTILINE) for pattern in patterns))


def finding(file: str, tool: Tool, *alternatives: PatternSet) -> FindingSignature:
    return FindingSignature(file, tool, alternatives)


def timeout_finding(file: str, tool: Tool, *alternatives: PatternSet) -> FindingSignature:
    """A signature over the diagnostic of a worker stopped at its deadline."""
    return FindingSignature(file, tool, alternatives, Ending.TIMEOUT)


EVALUATION_FAILURE_CODE = 75


def failure(
    file: str, tool: Tool, *patterns: str, code: int = EVALUATION_FAILURE_CODE
) -> AggregatorSignature:
    return AggregatorSignature(file, tool, code, tuple(all_of(pattern) for pattern in patterns))


def apalache_error(pattern: str) -> PatternSet:
    return all_of(r"^Apalache exited with status 255$", pattern)


TLC_GENERAL_ERROR = r"^TLC error code 1000 mapped to exit status 255$"

# TLC started but never began computing initial states: an escape here happens
# while TLC prepares liveness checking (tlc-009).
TLC_BEFORE_INITIAL_STATES = r"\A(?=[\s\S]*^Starting\.\.\. )(?![\s\S]*^Computing initial states\.\.\.$)"

# TLC prints the implied-temporal line when it has liveness obligations, a
# property with []<>, <>[], WF or SF, or fairness in the specification, and
# evaluates them while it explores states. An error-1000 escape after the
# initial states of such a run is tlc-010.
TLC_IMPLIED_TEMPORAL = r"^Implied-temporal checking--satisfiability problem has \d+ branch(?:es)?\.$"
TLC_LIVENESS_ERROR_AFTER_INITIAL_STATES = (
    rf"{TLC_IMPLIED_TEMPORAL}[\s\S]*^Finished computing initial states: "
)

# A TLC warning block: the "Warning:" line and its continuation lines, such as
# the location and "(Use the -nowarning option ...)", up to the next warning or
# error.
TLC_WARNING_BLOCK = r"Warning: [^\n]*\n(?:(?!Error: |Warning: )[^\n]*\n)*"

# The same escape while TLC evaluates the tableau on an initial state: a plain
# "Error:" line after "Computing initial states...", directly or after warnings
# that the evaluation printed, such as an EXCEPT on a missing field (corpus80
# 08f0b102), or after the progress line TLC prints when an initial state other
# than the first fails (corpus83 1b1b2375). An error in Init or in the invariant
# exits 75 instead; a wrapped RuntimeException stays with tlc-001 and tlc-003.
TLC_INITIAL_STATES_PROGRESS = r"Computed \d+ initial states?\.\.\.\n"
TLC_LIVENESS_ERROR_ON_INITIAL_STATE = (
    rf"{TLC_IMPLIED_TEMPORAL}[\s\S]*^Computing initial states\.\.\.\n"
    rf"(?:{TLC_WARNING_BLOCK}|{TLC_INITIAL_STATES_PROGRESS})*"
    r"Error: (?!TLC threw an unexpected exception\.)"
)

# Messages that TLC's standard modules raise with their own error codes
# (tlc-002), printed on the line after an "Evaluating ... failed." wrapper.
TLC_MODULE_ERROR_MESSAGE = (
    r"(?:Overflow when computing |Attempted to apply (?:Head|Tail) to the empty sequence\."
    r"|The (?:second|third) argument of |0\^0 is undefined\.)"
)


def tlc_runtime_error(*patterns: str) -> PatternSet:
    """An error-1000 escape while states are computed, outside tlc-009 and tlc-010."""
    return all_of(
        TLC_GENERAL_ERROR,
        rf"\A(?!{TLC_BEFORE_INITIAL_STATES})",
        rf"\A(?![\s\S]*{TLC_LIVENESS_ERROR_AFTER_INITIAL_STATES})",
        r"Error: TLC threw an unexpected exception\.",
        r"The exception was a java\.lang\.RuntimeException",
        *patterns,
    )


# A frame pair of a timeout's thread stacks (ADR 0021): FcnLambdaValue.apply
# formats the function for its domain-error message.
TLC_FORMATTING_DOMAIN_ERROR = (
    r"^\tat tlc2\.value\.impl\.Value\.toString\([^)\n]*\)\n"
    r"\tat tlc2\.value\.impl\.FcnLambdaValue\.apply\("
)
# A frame of the evaluator that TLC uses only to replay an error for its call stack.
TLC_CALL_STACK_FRAME = r"^\tat tlc2\.tool\.impl\.CallStackTool\."


# All four historical Manyan crash signatures were confirmed on this release.
# In particular, a fatal signal alone cannot identify either of the fixed bugs.
MANYAN_017_BANNER = r"^manyan version 0\.17\.0$"


# Keep signatures conservative. Add an alternative only after a crash has been
# confirmed to have the same root cause as the finding it names. Order matters:
# when several signatures match, the first one wins and the triager warns.
SIGNATURES = (
    finding("sany-001.md", Tool.PARSER,
            all_of(r"java\.util\.UnknownFormatConversionException: Conversion = ':'",
                   r"tla2sany\.semantic\.Errors\$ErrorDetails\.getMessage")),
    # An evaluation error in a constant eventuality escapes while TLC prepares liveness
    # checking, after "Starting..." and before it computes any initial state. The
    # context is what separates it from the error-1000 escapes of tlc-001 and
    # tlc-003, which occur while states are computed.
    finding("tlc-009.md", Tool.TLC,
            all_of(TLC_GENERAL_ERROR,
                   TLC_BEFORE_INITIAL_STATES,
                   r"^Error: TLC threw an unexpected exception\.$",
                   r"^The exception was a (?:tlc2\.tool\.EvalException|java\.lang\.RuntimeException)$")),
    # An evaluation error in a liveness obligation, after the initial states.
    # TLC prints either the wrapped diagnostic or only the behavior, so the
    # signature does not constrain the message; tlc_runtime_error excludes the
    # same context from tlc-001 and tlc-003.
    finding("tlc-010.md", Tool.TLC,
            all_of(TLC_GENERAL_ERROR, TLC_LIVENESS_ERROR_AFTER_INITIAL_STATES),
            all_of(TLC_GENERAL_ERROR, TLC_LIVENESS_ERROR_ON_INITIAL_STATE)),
    # TLC's evaluator exhausts the Java stack on a terminating recursion over a
    # few hundred elements. Generated modules recurse only through the
    # recursion library, whose definitions terminate. TLC reports the overflow
    # under 1005, or under the general error 1000 on some paths (corpus58).
    finding("tlc-performance-001.md", Tool.TLC,
            all_of(r"^TLC error code 100[05] mapped to exit status 255$",
                   r"^Error: This was a Java StackOverflowError\. It was probably the result$")),
    # A timed-out TLC whose thread builds the message of a function-domain error:
    # Value.toString called from FcnLambdaValue.apply. Outside the call-stack
    # replay, this is the first evaluation, whose formatting takes time exponential
    # in the nesting of failing lazy functions (corpus67 5319b006).
    timeout_finding("tlc-performance-002.md", Tool.TLC,
                    all_of(TLC_FORMATTING_DOMAIN_ERROR, rf"\A(?![\s\S]*{TLC_CALL_STACK_FRAME})")),
    # The same formatting under CallStackTool is the replay that collects the
    # error's call stack, whose frames grow with that formatting.
    timeout_finding("tlc-018.md", Tool.TLC,
                    all_of(TLC_FORMATTING_DOMAIN_ERROR, TLC_CALL_STACK_FRAME)),
    # A timed-out TLC that is still building the tableau of a temporal property,
    # before it explores a state: deduplicating particles by linear search
    # (corpus88: 229 of 230 TLC timeouts).
    timeout_finding("tlc-performance-003.md", Tool.TLC,
                    all_of(r"^\tat tlc2\.tool\.liveness\.TBGraph\.<init>\(")),
    # A stack overflow while TLC reconstructs a liveness counterexample: LiveCheck
    # prints the doubly wrapped exception and calls System.exit(1), so there is no
    # TLC error code, and the worker reports the exit with the TLC output that its
    # shutdown hook printed. Before that hook, the diagnostic was only the exit line
    # (corpus64 4c8676fa, d301ca55), which stays NEW.
    finding("tlc-019.md", Tool.TLC,
            all_of(r"^TLC worker exited while processing the input$",
                   r"^Checking temporal properties for ",
                   r"^The exception was a java\.util\.concurrent\.ExecutionException\n"
                   r": java\.lang\.StackOverflowError$")),
    # An evaluation error in a successor two or more steps deep: printing the
    # trace re-generates the failing state, cannot match it because comparing it
    # raises the same error, and calls System.exit(1) (corpus71 00eb6c89). Other
    # causes of a lost trace state, such as nondeterministic actions, print the
    # same two lines, so the signature also requires the evaluation error.
    finding("tlc-021.md", Tool.TLC,
            all_of(r"^TLC worker exited while processing the input$",
                   r"^The exception was a java\.lang\.RuntimeException$",
                   r"^Error: Failed to recover the initial state from its fingerprint\.\n"
                   r"Error: This is probably a TLC bug\(5\)\.$")),
    # An evaluation error forced by fingerprinting an initial state is raised
    # again when the error handler prints that state (corpus59 a96cc07a).
    finding("tlc-001.md", Tool.TLC,
            tlc_runtime_error(r"In applying the function", r"which is not in its domain\."),
            tlc_runtime_error(r"Attempted to compute the value of an expression of form\n"
                              r"CHOOSE x \\in S: P, but no element of S satisfied P\.")),
    finding("tlc-002.md", Tool.TLC,
            all_of(r"^TLC error code 2184 mapped to exit status 255$",
                   r"Error: Attempted to apply (?:Head|Tail) to the empty sequence\."),
            all_of(r"^TLC error code 2183 mapped to exit status 255$",
                   r"Error: The (?:second|third) argument of SubSeq must be in the domain of its first argument:"),
            all_of(r"^TLC error code 2180 mapped to exit status 255$", r"Error: 0\^0 is undefined\."),
            all_of(r"^TLC error code 2179 mapped to exit status 255$", r"Error: The second argument of \\div is 0\."),
            all_of(r"^TLC error code 2169 mapped to exit status 255$",
                   r"Error: The second argument of % should be a positive number"),
            all_of(r"^TLC error code 2169 mapped to exit status 255$",
                   r"Error: The second argument of \^ should be a natural number"),
            all_of(r"^TLC error code 2178 mapped to exit status 255$",
                   r"Overflow when computing "),
            # Printed without "Error:" after an "Evaluating action property ...
            # failed." wrapper (corpus83 76137ff2).
            all_of(r"^TLC error code 2181 mapped to exit status 255$",
                   r"^(?:Error: )?Attempted to compute cardinality of the value$"),
            # Community Modules overrides whose errors follow the TLA+ definition:
            # LongestCommonPrefix({}) is a CHOOSE over an empty set, and FoldBag of
            # a multiplicity outside Nat \ {0} applies pow outside its domain.
            all_of(r"^TLC error code 2283 mapped to exit status 255$",
                   r"^(?:Error: )?The argument of LongestCommonPrefix should be a non-empty set, but instead it is:"),
            all_of(r"^TLC error code 2176 mapped to exit status 255$",
                   r"^(?:Error: )?Applying FoldBag to the following value,$"),
            # The same module errors raised while TLC evaluates the invariant or [][A]_v,
            # printed without their own "Error:" prefix after the wrapper.
            all_of(r"^TLC error code 21(?:69|78|79|80|83|84) mapped to exit status 255$",
                   rf"^Error: Evaluating (?:invariant|action property) \w+ failed\.\n"
                   rf"{TLC_MODULE_ERROR_MESSAGE}")),
    # Community Modules overrides that reject arguments their TLA+ definitions
    # accept. The exit status is tlc-002's, but the error itself is the defect.
    finding("tlc-016.md", Tool.TLC,
            all_of(r"^TLC error code 2283 mapped to exit status 255$",
                   r"^(?:Error: )?The argument of IsInjective should be a function, but instead it is:$")),
    finding("tlc-017.md", Tool.TLC,
            all_of(r"^TLC error code 2154 mapped to exit status 255$",
                   r"tlc2\.overrides\.Functions\.antiFunction\(",
                   r"^occurs multiple times in the function domain\.$")),
    # ENABLED <<A>>_v whose A leaves a variable of v unassigned, evaluated while
    # TLC prepares a property on an initial state. An actual WF_v(A) raises the
    # same message as error 1000 (tlc-010), so error 2148 is the ENABLED path.
    finding("tlc-012.md", Tool.TLC,
            all_of(r"^TLC error code 2148 mapped to exit status 255$",
                   r"^Error: The action formula A appearing in a WF_v\(A\) or SF_v\(A\) operator does not specif")),
    finding("tlc-003.md", Tool.TLC,
            tlc_runtime_error(r"Attempted to compare the set .+ with the value:"),
            tlc_runtime_error(r"Attempted to compare overridden value .+ with non-overridden value:"),
            tlc_runtime_error(r"Attempted to compute the number of elements in the overridden value"),
            tlc_runtime_error(r"Attempted to enumerate S \\ T when S:"),
            tlc_runtime_error(r"Attempted to enumerate S \\cup T when S:"),
            tlc_runtime_error(r"Attempted to enumerate S \\cap T when neither S:"),
            tlc_runtime_error(r"Attempted to enumerate UNION\(s\), but some element of s is nonenumerable\."),
            tlc_runtime_error(r"Attempted to enumerate \{ x \\in S : p\(x\) \} when S:"),
            tlc_runtime_error(r"Attempted to enumerate a set of the form \[D -> R\],but the domain D:")),
    # An invariant evaluation error reported with the exit code and call stack of
    # a different, module-raised error. A module error inside the invariant
    # itself prints its own message after the wrapper and stays tlc-002, so the
    # lookahead excludes exactly the tlc-002 messages.
    finding("tlc-007.md", Tool.TLC,
            all_of(r"^TLC error code 21(?:69|78|79|80|83|84) mapped to exit status 255$",
                   rf"^Error: Evaluating invariant \w+ failed\.\n(?!{TLC_MODULE_ERROR_MESSAGE})",
                   r"^Error: The error occurred when TLC was evaluating the nested$")),
    # No signature for TLC's "cannot handle the temporal formula" (2213) and "must
    # be of forms" (2214): they stay NEW so that each rejected property is
    # classified by shape in tlc-temporal-formula-limits.md, where tlc-011 and
    # tlc-013 print the same diagnostics.
    finding("apalache-printer-008.md", Tool.TLC,
            all_of(r"^TLC error code 2102 mapped to exit status 255$",
                   r"Error: current state is not a legal state", r"/\\ step = null")),
    finding("apalache-bmc-001.md", Tool.APALACHE,
            all_of(r"scala\.NotImplementedError: A set filter over .+ is not implemented",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.rules\.SetFilterRule\.apply")),
    # The rule frame is what separates this from apalache-bmc-001: both report
    # NotImplementedError over the same symbolic-set representations, but from
    # SetMapRule and SetFilterRule respectively, and they are separate fixes.
    finding("apalache-bmc-014.md", Tool.APALACHE,
            all_of(r"scala\.NotImplementedError: A set map over .+ is not implemented",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.rules\.SetMapRule\.apply")),
    finding("apalache-bmc-003.md", Tool.APALACHE,
            apalache_error(r"checker error: Unexpected equality test over types")),
    finding("apalache-bmc-004.md", Tool.APALACHE,
            all_of(r"java\.lang\.ClassCastException: class com\.microsoft\.z3\.RealExpr cannot be cast to class com\.microsoft\.z3\.IntExpr",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.smt\.Z3SolverContext\.toArithExpr")),
    finding("apalache-bmc-005.md", Tool.APALACHE,
            all_of(r"java\.lang\.UnsupportedOperationException: Expansion of InfSet\[CellTFrom\(Int\)\] is not supported yet",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.rules\.QuantRule\.expandExistsOrForall")),
    finding("apalache-bmc-006.md", Tool.APALACHE,
            apalache_error(r"rewriter error: Do not know how pick an element from a set of type:")),
    finding("apalache-bmc-009.md", Tool.APALACHE,
            all_of(r"java\.lang\.IllegalArgumentException: requirement failed: The right-hand side of a function set should be: a finite set or a powerset",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.rules\.FunSetCtorRule\.apply")),
    # SetUnionRule accepts only a set of sets, not the PowSet cell of SUBSET S,
    # whatever expression yields that cell: a CHOOSE, a state variable, a fold
    # (corpus71).
    finding("apalache-bmc-010.md", Tool.APALACHE,
            all_of(r"internal error in type checking: Applying UNION to [\s\S]+? of type PowSet\[Set\(")),
    finding("apalache-bmc-011.md", Tool.APALACHE,
            all_of(r"java\.lang\.AssertionError: assertion failed",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.LazyEquality\.subsetEq",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.LazyEquality\.mkFunSetEq")),
    # Skolemizable \E over a set expression that evaluates to Int/Nat.
    # Distinct from apalache-bmc-005, which is the expansion path with the
    # "Expansion of InfSet[...]" message from QuantRule.expandExistsOrForAll.
    finding("apalache-bmc-012.md", Tool.APALACHE,
            all_of(r"java\.lang\.UnsupportedOperationException: Quantification over InfSet\[CellTFrom\(Int\)\] is not supported yet",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.rules\.QuantRule\.apply")),
    finding("apalache-bmc-018.md", Tool.APALACHE,
            all_of(r"java\.lang\.RuntimeException: The set \$C\$\d+ is statically empty\. Pick should not be called on that\.",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.rules\.support\.CherryPick\.pickFunFromFunSet")),
    finding("apalache-bmc-013.md", Tool.APALACHE,
            all_of(r"java\.util\.NoSuchElementException: key not found: \$C\$\d+",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.Binding\.apply",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.rules\.SetInRule\.apply",
                   r"at\.forsyte\.apalache\.tla\.bmcmt\.rules\.Fold(?:Set|Seq)Rule\.")),
    finding("apalache-cli-001.md", Tool.APALACHE,
            apalache_error(r"Input error \(see the manual\): Cardinality expected a finite set, found: (?:InfSet|FinFunSet|PowSet)\["),
            apalache_error(r"Input error \(see the manual\): Expected a constant integer range in \[ \.\. \]"),
            apalache_error(r"Input error \(see the manual\): Found a set map over an infinite set"),
            apalache_error(r"known limitation: FoldSet is not supported over an infinite set"),
            apalache_error(r"Input error \(see the manual\): Negative power at "),
            apalache_error(r"Input error \(see the manual\): (?:The power at|The result of) .+ exceedes the limit"),
            apalache_error(r"rewriter error: Accessing a non-existing variant option via tag "),
            apalache_error(r"rewriter error: Range bounds are too large to fit in scala\.Int"),
            apalache_error(r"error when rewriting to SMT: SMT \d+: z3 reports UNKNOWN"),
            apalache_error(r"rewriter error: Trying to expand a set of functions\. This will blow up the solver\."),
            apalache_error(r"known limitation: Attempted to expand a SUBSET of size 2\^\d+, "
                           r"whereas the built-in limit is 2\^\d+"),
            apalache_error(r"rewriter error: Too many elements to enumerate: \d+")),
    finding("apalache-optimizer-001.md", Tool.APALACHE,
            all_of(r"unexpected expression: undeclared operator LocalOp\d+\$\d+ \[FlatLanguagePred\]",
                   r"ConstSimplifier", r"ExprOptimizer")),
    finding("apalache-json-002.md", Tool.APALACHE,
            all_of(r"java\.lang\.OutOfMemoryError: Java heap space", r"DefaultType1Parser")),
    finding("apalache-assignments-001.md", Tool.APALACHE,
            apalache_error(r"^Assignment error: .+: (?:Illegal assignment inside an assignment-free expression\."
                           r"|Manual assignment is spurious, \w+ is already assigned!)")),
    # The empty unexpected expression, reported while TemporalPass is the latest
    # pass. apalache-optimizer-001 names an undeclared operator after the colon.
    finding("apalache-temporal-001.md", Tool.APALACHE,
            apalache_error(r"^PASS #\d+: TemporalPass\b(?:(?!^PASS #)[\s\S])*"
                           r"^<unknown>: unexpected expression: +E@")),
    finding("apalache-temporal-002.md", Tool.APALACHE,
            apalache_error(r"internal error in type checking: FoldSet argument \S+ should have the tag .+, found Bool\."),
            apalache_error(r"internal error in type checking: Inliner: Unable to unify the signature \S+ of \S+ with the type ")),
    # Without a temporal property, the same SubstRule message is the uninitialized
    # CONSTANTS case that its hint names; generated modules declare no constants.
    finding("apalache-temporal-003.md", Tool.APALACHE,
            all_of(r"^Apalache exited with status 255$",
                   r"^  > Set a temporal property to \w+",
                   r"^Input error \(see the manual\): SubstRule: Variable \S+ is not assigned a value")),
    finding("apalache-temporal-004.md", Tool.APALACHE,
            apalache_error(r"^java\.lang\.IllegalArgumentException: Variable names should never contain more than one separator$")),
    # The bounded checker meets a prime that the leads-to encoding left on a
    # non-variable subscript of <<A>>_v or [A]_v.
    finding("apalache-temporal-007.md", Tool.APALACHE,
            apalache_error(r"^<unknown>: rewriter error: Prime operator is only implemented for variables\b")),
    # The builder's stack-unsafe State.run, reached from the bounded checker's
    # encoding; the trace may start in collection or type-unifier frames above typecomp,
    # or in a simplifier mapped over the State, where the 1,024 printed frames below it
    # are only the IndexedStateT bind chain.
    # On Manyan v0.17.0, a domain error in Next follows the initial states
    # directly, without TLC's unexpected-exception wrapper, and exits 255 where
    # TLC exits 75.
    finding("manyan-005.md", Tool.GENERIC,
            all_of(MANYAN_017_BANNER, r"^Manyan exited with status 255$",
                   r"\A(?![\s\S]*^Error: TLC threw an unexpected exception\.$)",
                   rf"^Finished computing initial states: [^\n]*\n(?:{TLC_WARNING_BLOCK})*"
                   r"Error: In applying the function$")),
    # In the v0.17.0 campaign, the abort was in cup_merge and the segmentation
    # fault was in op_info. A sidecar without the banner stays NEW.
    finding("manyan-006.md", Tool.GENERIC,
            all_of(MANYAN_017_BANNER, r"^Manyan exited with status 134$")),
    finding("manyan-007.md", Tool.GENERIC,
            all_of(MANYAN_017_BANNER, r"^Manyan exited with status 139$")),
    # The identifier is undefined because v0.17.0 evaluated a state function too early.
    finding("manyan-008.md", Tool.GENERIC,
            all_of(MANYAN_017_BANNER, r"^Manyan exited with status 255$",
                   r"^(?:: )?In evaluation, the identifier \S+ is either undefined or not an operator\.$")),
    finding("apalache-builder-001.md", Tool.APALACHE,
            apalache_error(r"^java\.lang\.StackOverflowError\n(?:\tat .+\n)*?"
                           r"\tat (?:at\.forsyte\.apalache\.tla\.typecomp\.|scalaz\.IndexedStateT\.)")),
)

# These signatures intentionally use only diagnostics that uniquely identify a
# documented class. Generic infinite-set and malformed-operand messages remain NEW.
#
# An aggregator entry stores one line, not a transcript: the checker keeps the
# first "Error:" line and truncates it to CheckerFailure.MAXIMUM_DETAIL_CHARACTERS
# (80) with an ellipsis. An alternative here must therefore match a single
# truncated line -- a multi-pattern all_of() can never match -- and must be
# anchored at the start so a cut tail cannot defeat it. TLC frequently reports a
# wrapper first ("Evaluating invariant Inv failed.", "TLC threw an unexpected
# exception.", "Attempted to apply the operator overridden by the Java method"),
# so the root cause is not in the stored line at all and those groups stay NEW.
AGGREGATOR_SIGNATURES = (
    failure("function-application-outside-domain.md", Tool.TLC,
            r"^In applying the function$", r"^Attempted to apply function:$",
            # TLC stores sequences and tuples as tuple values, so indexing one
            # outside 1..Len reports this instead; corpus17 adds direct reads.
            r"^Attempted to access index -?\d+ of tuple$"),
    # Four TLC messages open with this prefix, and TLC line-wraps them at
    # different points, so the stored first line separates only one of them:
    # "...of an expression of" is always "form CHOOSE x \in S: P, but S was not
    # enumerable", a different conformance class. The "...of form" spelling is
    # shared by the no-witness CHOOSE, the N-tuples CHOOSE, and SUBSET over a
    # non-enumerable set; 40 sampled corpus14 entries were all the first, so it
    # stays here, but a reruns check is the only way to split it further.
    failure("choose-without-witness.md", Tool.TLC,
            r"^Attempted to compute the value of an expression of form$",
            # The Community Modules override of LongestCommonPrefix rejects {}, for
            # which the definition is a CHOOSE over an empty set of common prefixes.
            r"^The argument of LongestCommonPrefix should be a non-empty set, but instead it i"),
    failure("tlc-016.md", Tool.TLC,
            r"^The argument of IsInjective should be a function, but instead it is:$"),
    # TLC stores the line after the override wrapper. In tla2tools only FcnRcdValue
    # prints "The value" on a line of its own, for a function domain with
    # duplicates. Of the Community Modules overrides, only AntiFunction and the
    # SVG module, which no library selects, construct a FcnRcdValue.
    failure("tlc-017.md", Tool.TLC, r"^The value$"),
    failure("bag-nonpositive-multiplicity.md", Tool.TLC,
            r"^Applying FoldBag to the following value,$"),
    failure("choose-over-infinite-set.md", Tool.TLC,
            r"^Attempted to compute the value of an expression of$"),
    failure("head-of-empty-sequence.md", Tool.TLC,
            r"^Attempted to apply Head to the empty sequence\.$"),
    failure("case-without-matching-arm.md", Tool.TLC,
            r"^Attempted to evaluate a CASE with no conditions true\.$",
            r"^In computing (?:next states|ENABLED), TLC encountered a CASE with no conditions true\.$"),
    failure("subseq-outside-domain.md", Tool.TLC,
            r"^The (?:second|third) argument of SubSeq must be in the domain of its first argument:$"),
    failure("tail-of-empty-sequence.md", Tool.TLC,
            r"^Attempted to apply Tail to the empty sequence\.$"),
    failure("zero-power-zero-tlc-fails.md", Tool.TLC, r"^0\^0 is undefined\.$"),
    failure("integer-outside-tlc-range.md", Tool.TLC,
            r"^TLC can't handle a number this big\.$",
            # Any operator whose result leaves TLC's integer range reports this;
            # corpus8 adds a multiplication to corpus3's exponentiations.
            r"^Overflow when computing "),
    failure("modulo-nonpositive-divisor.md", Tool.TLC,
            r"^The second argument of % should be a positive number"),
    failure("division-by-zero-tlc-fails.md", Tool.TLC,
            r"^The second argument of \\div is 0\.$"),
    failure("infinite-set-as-state-value.md", Tool.TLC,
            r"^TLC has found a state in which the value of a variable contains (?:Int|Nat|STRING|Seq\(.*)$"),
    failure("filter-over-infinite-set.md", Tool.TLC,
            r"^Attempted to enumerate \{ x \\in S : p\(x\) \} when S:$"),
    failure("union-containing-infinite-set.md", Tool.TLC,
            r"^Attempted to enumerate UNION\(s\), but some element of s is nonenumerable\.$",
            r"^Attempted to enumerate S \\cup T when S:$"),
    failure("function-over-infinite-domain.md", Tool.TLC,
            r"^Attempted to enumerate a set of the form \[D -> R\],but the domain D:$",
            # Truncation cuts the tail whenever the overridden value prints long,
            # so anchor on the value name and not on the closing period.
            r"^Attempted to compute the number of elements in the overridden value (?:Int|Nat|Seq\()"),
    failure("string-set-tlc-fails.md", Tool.TLC,
            r"^Attempted to compute the number of elements in the overridden value STRING"),
    # A membership test against a filter over Nat whose predicate raises. TLC
    # reports neither the enumeration limit nor the underlying error.
    failure("filter-over-infinite-set.md", Tool.TLC, r"^Cannot decide if element:$"),
    failure("quantification-over-infinite-set.md", Tool.TLC,
            r"^TLC encountered (?:the |a )non-enumerable quantifier bound$"),
    failure("finite-set-containing-infinite-set.md", Tool.TLC,
            # Truncation drops the "with <value>:" tail whenever the compared
            # value is long, so match only the prefix TLC always emits.
            r"^Attempted to compare (?:the set|overridden value) ",
            r"^Attempted to check equality of the set .+(?: with the value:|…)$"),
    # The same operand reached as the element of a membership test rather than
    # as a value being compared. TLC names the element, not the set, so the
    # finite-set-containing-infinite-set alternatives above cannot match.
    failure("infinite-set-as-membership-element.md", Tool.TLC,
            r"^Attempted to check if the non-enumerable value$"),
    failure("cardinality-of-infinite-set.md", Tool.TLC,
            r"^Attempted to compute cardinality of the value$"),
    failure("difference-with-infinite-set.md", Tool.TLC,
            r"^Attempted to enumerate S \\ T when S:$"),
    failure("intersection-of-infinite-sets.md", Tool.TLC,
            r"^Attempted to enumerate S \\cap T when neither S:$"),
    failure("subset-test-over-infinite-set.md", Tool.TLC,
            r"^Attempted to evaluate an expression of form S \\subseteq T, but S was not enumer"),
    failure("cartesian-product-with-infinite-set.md", Tool.TLC,
            r"^Attempted to enumerate a set of the form s1 \\X s2 \.\.\. \\X sn,$"),
    failure("function-set-over-infinite-set.md", Tool.TLC,
            r"^Attempted to enumerate a set of the form \[D -> R\],but the range R:$"),
    failure("negative-exponent-tlc-fails.md", Tool.TLC,
            r"^The second argument of \^ should be a natural number"),
    failure("apalache-printer-008.md", Tool.TLC,
            r"^Attempted to evaluate an expression of form P (?:=>|<=>|/\\|\\/) Q when P",
            r"^A non-boolean expression ",
            r"^Attempted to apply the operator ~ to a non-boolean$",
            r"^Evaluating an expression of the form t \\o s when s is not a sequence:$",
            r"^Attempted to check if the value:$",
            # A LET body that absorbed a conjunct leaves a state variable
            # unassigned, so TLC evaluates an identifier the IR always binds.
            r"^In evaluation, the identifier \w+ is either undefined or not an operator\.",
            # The same absorption inside Next: every generated action primes
            # every variable, so an unprimed one means the source lost a
            # conjunct that the IR still has.
            r"^Successor state is not completely specified by action ",
            r"^TLC expected a boolean value, but did not find one",
            r"^Attempted to check equality of integer -?\d+ with non-integer:",
            r"^Attempted to apply the operator DOMAIN to a non-function",
            # A TLC module override refusing an operand of the wrong Java value
            # class. Reachable only once the detail stores the innermost
            # failure: before that, the override wrapper was the stored line.
            r"^Cannot cast tlc2\.value\.\S+ to tlc2\.value\.\S+$"),
    # Inv is Bool in the IR, so a set-valued invariant is printed source that
    # no longer denotes the tree. A constant FALSE invariant is the separate,
    # legitimate TLC restriction below and must not match here.
    failure("apalache-printer-008.md", Tool.TLC,
            r"^The invariant of Inv is equal to (?!FALSE$)", code=150),
    failure("constant-false-invariant.md", Tool.TLC,
            r"^The invariant of Inv is equal to FALSE$", code=150),
    failure("constant-property-tlc-rejects.md", Tool.TLC,
            r"^The property of PropC? is equal to FALSE$",
            r"^The spec is trivially false because \w+ is false\.$", code=150),
    failure("constant-property-tlc-rejects.md", Tool.TLC,
            r"^Temporal formula is a tautology \(its negation is unsatisfiable\)\.$"),
    # TLC declines an operand whose finiteness it cannot decide; Apalache
    # answers TRUE for the same set. Reachable once the detail stores the
    # innermost failure, since TLC reports this inside the override wrapper.
    failure("apalache-bmc-007.md", Tool.TLC,
            r"^Attempted to check if expression of form \{x \\in S : p\(x\)\} is a finite set",
            # The same operand reached as a set expression rather than a filter,
            # for example "Nat \\cap Int" or "{0} \\cup Int \\ Nat".
            r"^Attempted to check if the set "),
    failure("non-enumerable-initial-assignment.md", Tool.TLC,
            r"^In computing initial states, the right side of \\IN is not enumerable\.$",
            # The same enumeration limit reached from the next-state action.
            r"^In computing next states, the right side of \\IN is not enumerable\.$"),
    # ENABLED UNCHANGED e for a non-variable e. An actual WF_v(A) raises the same
    # message only while TLC checks liveness, as an error-1000 crash (tlc-010),
    # so an exit-75 failure stored by the aggregator is the ENABLED path.
    failure("tlc-012.md", Tool.TLC,
            r"^The action formula A appearing in a WF_v\(A\) or SF_v\(A\) operator does not specif"),
    failure("modulo-by-zero-apalache-fails.md", Tool.APALACHE,
            r"^Input error \(see the manual\): Mod by zero at "),
    failure("division-by-zero-apalache-fails.md", Tool.APALACHE,
            r"^Input error \(see the manual\): Division by zero at "),
    failure("zero-power-zero-apalache-fails.md", Tool.APALACHE,
            r"^Input error \(see the manual\): 0 \^ 0 is undefined$"),
    failure("sequence-set-unsupported.md", Tool.APALACHE,
            r"^<unknown>: unsupported expression: Seq\(_\) produces an infinite set"),
    failure("string-set-unsupported.md", Tool.APALACHE,
            r"^<unknown>: unsupported expression: STRING$"),
    failure("enabled-apalache-unsupported.md", Tool.APALACHE,
            r"^<unknown>: unsupported expression: ENABLED\b"),
    failure("fairness-apalache-unsupported.md", Tool.APALACHE,
            r"^scala\.NotImplementedError: Handling fairness is not supported yet!$"),
)

ENTRY_NAME = re.compile(r"(?P<hash>[0-9a-f]{64})\.cbor\Z")
STACKTRACE_NAME = re.compile(r"(?P<hash>[0-9a-f]{64})\.stacktrace\Z")
CSV_HEADER = ("entry_hash", "issue")
NEW_FINDING = "NEW"

# A worker timeout is the harness killing a slow run; the diagnostic carries no
# tool output to classify against a finding. Bucket it separately so that NEW
# keeps meaning "an unclassified crash that needs investigation". The message is
# "<Apalache|TLC> worker timed out after <Duration>" (IsolatedWorkerProcess), or
# "<name> timed out after <Duration>" for the generic checker (ADR 0033 §4).
WORKER_TIMEOUT = "TIMEOUT"
WORKER_TIMEOUT_PATTERN = re.compile(r"^[\w .+-]+ timed out after PT", re.MULTILINE)

# Checkers of one tool that explore states in a different order, TLC with one
# and with n workers, may stop at different errors when an input reaches both
# an invariant violation and an evaluation error (ADR 0018, "Nondeterministic
# first error"). Such an entry is no defect. Like a timeout it names no
# document, so it gets its own bucket rather than NEW.
FIRST_ERROR_RACE = "FIRST_ERROR"
# Completed searches of one input that reached different numbers of distinct
# states (ADR 0019). No signature explains it, and it takes precedence over the
# verdicts: a failing third checker must not hide it behind its own document.
STATE_COUNT = "STATE_COUNT"
# A replayed counterexample (ADR 0034) that a checker did not confirm: its trace is
# not a behavior, its last state is not what its checker claimed, or a checker
# evaluates a partial term in its states differently. Its checkers need not
# disagree, and no conformance signature applies, so it gets its own bucket.
REPLAY = "REPLAY"
REPLAY_KIND = "trace"
AGGREGATOR_DIRECTORY = "03aggregator-fail"
AGGREGATOR_REPORT = "03aggregator-fail-triage.csv"
VALID_VERDICTS = frozenset(("pass", "counterexample", "fail", "crashed"))


def validate_catalog_references(
    directories: Sequence[Path], referenced_files: set[str], description: str
) -> None:
    files_by_name: dict[str, list[Path]] = {}
    for directory in directories:
        if not directory.is_dir():
            raise TriageError(f"{description} directory does not exist: {directory}")
        for document in directory.rglob("*.md"):
            if document.name == "README.md":
                continue
            files_by_name.setdefault(document.name, []).append(document)

    for referenced_file in sorted(referenced_files):
        matches = files_by_name.get(referenced_file, [])
        if not matches:
            raise TriageError(
                f"signature references missing {description}: {referenced_file}"
            )
        if len(matches) > 1:
            locations = ", ".join(str(path) for path in sorted(matches))
            raise TriageError(
                f"signature references ambiguous {description} "
                f"{referenced_file}: {locations}"
            )


def validate_signature_catalog(repository_root: Path) -> None:
    findings = repository_root / "findings"
    conformance = repository_root / "conformance"
    validate_catalog_references(
        (findings,),
        {signature.finding_file for signature in SIGNATURES},
        "finding",
    )
    validate_catalog_references(
        (findings, conformance),
        {signature.issue_file for signature in AGGREGATOR_SIGNATURES},
        "triage document",
    )


def run_ending(diagnostic: str) -> Ending:
    return Ending.TIMEOUT if WORKER_TIMEOUT_PATTERN.search(diagnostic) else Ending.COMPLETED


def classify(crash_kind: CrashKind, diagnostic: str, entry_hash: str) -> str:
    """Labels a crash with the first signature of its tool and run ending.

    A timeout that no timeout signature explains is TIMEOUT, not NEW: most are
    slow inputs, and their stacks are evidence to read, not a defect.
    """
    ending = run_ending(diagnostic)
    matches = [
        signature.finding_file
        for signature in SIGNATURES
        if signature.tool is crash_kind.tool
        and signature.ending is ending
        and signature.matches(diagnostic)
    ]
    if not matches and ending is Ending.TIMEOUT:
        return WORKER_TIMEOUT
    return first_match(matches, f"{crash_kind.value}/{entry_hash}", "findings")


def is_first_error_race(results: dict[Checker, CheckerResult]) -> bool:
    """Whether the checkers of one tool split into a counterexample and an evaluation error.

    Checkers of every other tool must report the counterexample too, so that the
    split explains the whole disagreement; otherwise the entry is classified as usual.
    """
    for tool in Tool:
        own = [result for checker, result in results.items() if checker.tool is tool]
        others = [result for checker, result in results.items() if checker.tool is not tool]
        verdicts = {result.verdict for result in own}
        if (
            verdicts == {"counterexample", "fail"}
            and all(
                result.code == EVALUATION_FAILURE_CODE
                for result in own
                if result.verdict == "fail"
            )
            and all(result.verdict == "counterexample" for result in others)
        ):
            return True
    return False


def reach_different_states(results: dict[Checker, CheckerResult]) -> bool:
    """Whether completed searches report different numbers of distinct states."""
    counts = {
        result.reachable_states
        for result in results.values()
        if result.reachable_states is not None
    }
    return len(counts) > 1


def classify_aggregator(
    results: dict[Checker, CheckerResult], entry_hash: str
) -> str:
    if reach_different_states(results):
        return STATE_COUNT
    if is_first_error_race(results):
        return FIRST_ERROR_RACE
    matches = [
        signature.issue_file
        for signature in AGGREGATOR_SIGNATURES
        if signature.matches(results)
    ]
    return first_match(matches, f"{AGGREGATOR_DIRECTORY}/{entry_hash}", "issues")


def classify_fail(fail_kind: FailKind, result: CheckerResult, entry_hash: str) -> str:
    """Labels a checker failure with the first deviation document of its tool."""
    matches = [
        signature.issue_file
        for signature in AGGREGATOR_SIGNATURES
        if signature.failed_tool is fail_kind.checker.tool and signature.explains(result)
    ]
    return first_match(matches, f"{fail_kind.value}/{entry_hash}", "issues")


def first_match(matches: Sequence[str], location: str, description: str) -> str:
    """Return the first match in catalog order, warning when several documents match.

    Catalog order is the tie-break: a signature listed earlier takes precedence, so
    place a narrow signature before a broader one that overlaps it.
    """
    distinct = list(dict.fromkeys(matches))
    if not distinct:
        return NEW_FINDING
    if len(distinct) > 1:
        print(
            f"triager: warning: {location} matches multiple {description}: "
            f"{', '.join(distinct)}; using {distinct[0]}",
            file=sys.stderr,
        )
    return distinct[0]


def require_regular_file(path: Path, description: str) -> None:
    if path.is_symlink() or not path.is_file():
        raise TriageError(f"{description} is not a regular file: {path}")


def read_diagnostic(path: Path) -> str:
    require_regular_file(path, "crash diagnostic")
    try:
        return path.read_text(encoding="utf-8")
    except UnicodeDecodeError as error:
        raise TriageError(f"crash diagnostic is not valid UTF-8: {path}") from error
    except OSError as error:
        raise TriageError(f"cannot read crash diagnostic {path}: {error}") from error


def decode_cbor(path: Path) -> Any:
    require_regular_file(path, "corpus entry")
    if cbor2 is None:
        raise TriageError(
            "reading corpus entries requires cbor2; install script/requirements.txt"
        )
    try:
        with path.open("rb") as source:
            decoder = cbor2.CBORDecoder(source)
            document = decoder.decode()
            if source.read(1):
                raise TriageError(f"corpus entry has trailing CBOR data: {path}")
            return document
    except TriageError:
        raise
    except CBOR_READ_ERRORS as error:
        raise TriageError(f"cannot decode corpus entry {path}: {error}") from error


def require_map(value: Any, field: str, path: Path) -> dict[Any, Any]:
    if not isinstance(value, dict):
        raise TriageError(f"corpus entry field '{field}' must be a map: {path}")
    return value


def read_checker_result(
    stages: dict[Any, Any], checker: Checker, path: Path
) -> CheckerResult:
    metadata = require_map(
        stages.get(checker.value), f"stages.{checker.value}", path
    )
    verdict = metadata.get("verdict")
    if verdict not in VALID_VERDICTS:
        raise TriageError(
            f"corpus entry has invalid stages.{checker.value}.verdict: {path}"
        )
    code = metadata.get("code")
    if code is not None and (isinstance(code, bool) or not isinstance(code, int)):
        raise TriageError(
            f"corpus entry field 'stages.{checker.value}.code' must be an integer: {path}"
        )
    detail = metadata.get("detail")
    if detail is not None and not isinstance(detail, str):
        raise TriageError(
            f"corpus entry field 'stages.{checker.value}.detail' must be text: {path}"
        )
    if verdict == "fail" and code is None:
        raise TriageError(
            f"corpus entry failed stage '{checker.value}' has no code: {path}"
        )
    if verdict != "fail" and (code is not None or detail is not None):
        raise TriageError(
            f"corpus entry non-failed stage '{checker.value}' has failure metadata: {path}"
        )
    return CheckerResult(
        verdict, code, detail, read_reachable_states(metadata, checker, path)
    )


def read_reachable_states(
    metadata: dict[Any, Any], checker: Checker, path: Path
) -> int | None:
    metrics = metadata.get("metrics")
    if metrics is None:
        return None
    metrics = require_map(metrics, f"stages.{checker.value}.metrics", path)
    if metrics.get("phase") != "complete":
        return None
    count = metrics.get("distinctStates")
    if count is not None and (isinstance(count, bool) or not isinstance(count, int)):
        raise TriageError(
            f"corpus entry field 'stages.{checker.value}.metrics.distinctStates' "
            f"must be an integer: {path}"
        )
    return count


def read_aggregator_results(path: Path) -> dict[Checker, CheckerResult]:
    document = require_map(decode_cbor(path), "document", path)
    stages = require_map(document.get("stages"), "stages", path)
    aggregator = require_map(stages.get("aggregator"), "stages.aggregator", path)
    if aggregator.get("verdict") != "fail":
        raise TriageError(f"entry in aggregator-fail does not have fail verdict: {path}")
    # An entry records exactly the checkers its corpus runs (ADR 0016 §5).
    results = {
        checker: read_checker_result(stages, checker, path)
        for checker in Checker
        if checker.value in stages
    }
    if len(results) < 2:
        raise TriageError(f"aggregator entry has fewer than two checker results: {path}")
    # The metamorphic oracle (ADR 0016 §3) fails an entry on any counterexample,
    # so checkers that agree on a counterexample still land here.
    verdicts = {result.verdict for result in results.values()}
    if (
        len(verdicts) == 1
        and verdicts != {"counterexample"}
        and not reach_different_states(results)
    ):
        raise TriageError(f"aggregator entry contains agreeing checker results: {path}")
    if "crashed" in (result.verdict for result in results.values()):
        raise TriageError(f"aggregator entry contains a crashed checker result: {path}")
    return results


def read_fail_result(path: Path, checker: Checker) -> CheckerResult:
    document = require_map(decode_cbor(path), "document", path)
    stages = require_map(document.get("stages"), "stages", path)
    result = read_checker_result(stages, checker, path)
    if result.verdict != "fail":
        raise TriageError(f"entry in {checker.value} fail directory does not fail: {path}")
    return result


def list_entries(directory: Path, description: str) -> dict[str, Path]:
    """The CBOR entries of a directory that holds nothing else, by hash."""
    if directory.is_symlink() or not directory.is_dir():
        raise TriageError(f"{description} directory does not exist: {directory}")
    try:
        children = list(directory.iterdir())
    except OSError as error:
        raise TriageError(f"cannot list {description} directory {directory}: {error}") from error

    entries = {}
    for path in children:
        entry_match = ENTRY_NAME.fullmatch(path.name)
        if entry_match is None:
            raise TriageError(f"unexpected file in {description} directory: {path}")
        require_regular_file(path, f"{description} entry")
        entries[entry_match.group("hash")] = path
    return entries


def is_replay(path: Path) -> bool:
    """Whether an entry is a replayed counterexample, judged by its prediction (ADR 0034)."""
    document = require_map(decode_cbor(path), "document", path)
    return document.get("kind") == REPLAY_KIND


def classify_aggregator_directory(corpus: Path) -> list[tuple[str, str]]:
    entries = list_entries(corpus / AGGREGATOR_DIRECTORY, "aggregator")
    return [
        (entry_hash, REPLAY if is_replay(path)
         else classify_aggregator(read_aggregator_results(path), entry_hash))
        for entry_hash, path in sorted(entries.items())
    ]


def classify_fail_directory(corpus: Path, fail_kind: FailKind) -> list[tuple[str, str]]:
    entries = list_entries(corpus / fail_kind.value, f"{fail_kind.checker.value} fail")
    return [
        (
            entry_hash,
            classify_fail(fail_kind, read_fail_result(path, fail_kind.checker), entry_hash),
        )
        for entry_hash, path in sorted(entries.items())
    ]


def classify_directory(corpus: Path, crash_kind: CrashKind) -> list[tuple[str, str]]:
    directory = corpus / crash_kind.value
    if directory.is_symlink() or not directory.is_dir():
        raise TriageError(f"crash directory does not exist: {directory}")

    entries: dict[str, Path] = {}
    stacktraces: dict[str, Path] = {}
    try:
        children = list(directory.iterdir())
    except OSError as error:
        raise TriageError(f"cannot list crash directory {directory}: {error}") from error

    for path in children:
        entry_match = ENTRY_NAME.fullmatch(path.name)
        if entry_match:
            require_regular_file(path, "corpus entry")
            entries[entry_match.group("hash")] = path
            continue

        stacktrace_match = STACKTRACE_NAME.fullmatch(path.name)
        if stacktrace_match:
            require_regular_file(path, "crash diagnostic")
            stacktraces[stacktrace_match.group("hash")] = path
            continue

        raise TriageError(f"unexpected file in crash directory: {path}")

    missing_stacktraces = sorted(entries.keys() - stacktraces.keys())
    if missing_stacktraces:
        entry_hash = missing_stacktraces[0]
        raise TriageError(
            f"crash entry has no matching diagnostic: {directory / (entry_hash + '.cbor')}"
        )

    orphan_stacktraces = sorted(stacktraces.keys() - entries.keys())
    if orphan_stacktraces:
        entry_hash = orphan_stacktraces[0]
        raise TriageError(
            "crash diagnostic has no matching entry: "
            f"{directory / (entry_hash + '.stacktrace')}"
        )

    return [
        (
            entry_hash,
            classify(
                crash_kind,
                read_diagnostic(stacktraces[entry_hash]),
                entry_hash,
            ),
        )
        for entry_hash in sorted(entries)
    ]


def write_report(path: Path, rows: Sequence[tuple[str, str]]) -> None:
    temporary_path: Path | None = None
    try:
        with tempfile.NamedTemporaryFile(
            mode="w",
            encoding="utf-8",
            newline="",
            prefix=f".{path.name}.",
            suffix=".tmp",
            dir=path.parent,
            delete=False,
        ) as output:
            temporary_path = Path(output.name)
            writer = csv.writer(output, lineterminator="\n")
            writer.writerow(CSV_HEADER)
            writer.writerows(rows)
            output.flush()
            os.fsync(output.fileno())
        os.replace(temporary_path, path)
        temporary_path = None
    except OSError as error:
        raise TriageError(f"cannot write triage report {path}: {error}") from error
    finally:
        if temporary_path is not None:
            try:
                temporary_path.unlink(missing_ok=True)
            except OSError:
                pass


def has_directory(corpus: Path, name: str) -> bool:
    return (corpus / name).exists() or (corpus / name).is_symlink()


def triage(corpus: Path, repository_root: Path) -> list[Path]:
    if corpus.is_symlink() or not corpus.is_dir():
        raise TriageError(f"corpus directory does not exist: {corpus}")

    validate_signature_catalog(repository_root)
    # A corpus created before a checker existed has no directories for it.
    reports: dict[CrashKind | FailKind, list[tuple[str, str]]] = {
        crash_kind: classify_directory(corpus, crash_kind)
        for crash_kind in CrashKind
        if has_directory(corpus, crash_kind.value)
    }
    reports.update(
        (fail_kind, classify_fail_directory(corpus, fail_kind))
        for fail_kind in FailKind
        if has_directory(corpus, fail_kind.value)
    )
    aggregator_rows = classify_aggregator_directory(corpus)

    report_paths = []
    for kind, rows in reports.items():
        report_path = corpus / kind.report_name
        write_report(report_path, rows)
        report_paths.append(report_path)
    aggregator_report = corpus / AGGREGATOR_REPORT
    write_report(aggregator_report, aggregator_rows)
    report_paths.append(aggregator_report)
    return report_paths


def parse_arguments(arguments: Sequence[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Classify corpus crashes, checker failures and aggregator failures."
    )
    parser.add_argument("corpus", type=Path, help="initialized FuzzTLA corpus directory")
    return parser.parse_args(arguments)


def main(arguments: Sequence[str] | None = None) -> int:
    options = parse_arguments(arguments)
    repository_root = Path(__file__).resolve().parent.parent
    try:
        reports = triage(options.corpus.resolve(), repository_root)
    except TriageError as error:
        print(f"triager: {error}", file=sys.stderr)
        return 1

    for report in reports:
        print(report)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
