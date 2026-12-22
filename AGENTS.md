# Repository instructions

This project is under active development. All input and output formats may change
without notice, backward compatibility, and legacy support.

## Architecture

Read the relevant documents in [`docs/architecture`](docs/architecture/) before
planning or implementing architectural changes:

- [`fuzzing-workflows.md`](docs/architecture/fuzzing-workflows.md) defines the
  overall fuzzing pipeline and corpus flow.
- [`ir-generators.md`](docs/architecture/ir-generators.md) defines the design
  constraints for `io.github.tlaplus.hardening.gen` and its `engine` package.

`make architecture` builds the [architecture atlas](docs/manual/architecture-atlas.md):
module, package and class diagrams generated from the code. Mark the types that
carry a new package `@Key` with an `@ArchRole`, and give every package a
`package-info.java`; `ArchitectureAnnotationsTest` checks both.

Follow the documented architecture when modifying these areas. If a change
intentionally revises the architecture, ask the user, then update the corresponding
document in the same change and state the deviation explicitly.

## Skills

[`.agents/skills`](.agents/skills/) holds the skills for triage, for Claude Code and Codex alike:
`triage-corpus`, `add-regression-tests` and `cross-check-findings`. `.claude/skills` links to them.
Edit the files under `.agents/skills`, and use only what both tools support: the frontmatter fields
`name` and `description`. `script/test_skills.py` checks them.

## Technical writing

Write architecture and design documents for senior software engineers and
computer scientists. Keep the text concise and to the point. State purpose and
scope early, use precise terms and direct sentences, and distinguish implemented
behavior from proposals.

When writing findings and conformance issues, add the commit hashes of: fuzztla,
TLC, and Apalache, and of the generic checker when one is involved, such as Manyan
([ADR 0033](docs/decisions/0033-generic-checker.md)).

## Coding rules

**Represent a concept once.** If `parser`, `tlc` and `apalache` (or any other fixed
set of alternatives) appear as parallel fields, accessors, or copy-pasted branches,
key a map or an enum by the concept instead. Per-alternative facts belong on the
enum constant, not in a `switch` far from it. Adding a fourth alternative must be a
local change.

**No copied helpers.** Before writing a small utility, search for it. One home each,
in a leaf package everything may depend on. Two records that differ only in a
message or a default are one record.

**Write the third copy as a shared abstraction.** Two similar bodies may stay; the
third is a template method, a shared record, or a common loop. Duplicated logic
drifts.

**One reason to change per class.** Layout, config parsing, locking, persistence,
transactions and recovery are separate types even behind one façade. Treat >400
lines in a class, >60 in a method, or >5 parameters as a design signal: group
related parameters into a record rather than adding another positional argument.

**Type the boundaries.** Do not pass an enum as a `String` across an internal API,
and do not widen an enum's visibility with a string instead. Repeated field-name
literals get one named constant. Prefer encodings that fail at compile time over
hand-maintained arithmetic (for example CBOR definite-length map sizes) — if such
arithmetic is unavoidable, cover it with a round-trip test.

**Import classes.** Name a class by its simple name and import it, in tests as in
main code: no `io.github.tlaplus.hardening.gen.GeneratedSpec` or `java.util.Arrays`
inline. Qualify a name only where two imported classes share it. Package names in
strings and comments are data and stay as they are.

**Pin implicit contracts with tests.** Where declaration order, catalog order, or
enum ordinals are part of a stored format or wire encoding, a comment is not
enough; add a test that fails on reorder.

**Keep the layering.** `common.ArchModule` declares which top-level packages each
may depend on, and `LayeringTest` fails on any other dependency
([ADR 0022](docs/decisions/0022-architecture-atlas.md)). In short, dependencies
run `checker`, `gen`, `signature`, `mutation` → `corpus` → `config` → `workflow`
→ `cli`, and `corpus` → `database` → `cli`
([ADR 0009](docs/decisions/0009-corpus-database.md)), with `common` a leaf every
package may import. `database` stays below `config` and `workflow`: `cli` passes
it the input replay as an interface. No upward imports. Widening a constant's
allowed list is an architectural change: say why in the change. `config` keys its stage tables by `corpus.CorpusStage`
([ADR 0004](docs/decisions/0004-stage-identity.md)). Validation and parsing policy do not belong
in the storage layer; storage returns bytes and lets the caller interpret them.

**Keep CLI classes thin.** Rendering and formatting live in testable types that do
not depend on picocli; the command wires them together.

**Do not poll where you can signal.** Cancellation and shutdown paths propagate an
explicit signal rather than waking on a timer.

**Document lifecycle differences in the interface.** If implementations of an
abstraction differ in a way callers depend on (for example per-input versus
long-lived worker processes), state it on the interface or remove the dependency.
