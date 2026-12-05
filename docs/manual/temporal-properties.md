# Safety, liveness and fairness

In a default property-based campaign (`pbt`), FuzzTLA generates modules and asks
TLC and Apalache to check the state invariant `Inv`. Some inputs also generate a
property `Prop`. This can express safety, such as `[](pending >= 0)`, or liveness,
such as `(pending > 0) ~> (pending = 0)`: whenever work is pending, it eventually clears.
A state invariant is checked over reachable states; liveness is about whole,
potentially infinite behaviors. A finite state space does not rule out a liveness
violation: a behavior can stutter forever without making progress.

## 1. Enabling the operators

`fuzztla init --how=pbt` enables action and temporal generation by default:

```toml
[generator]
kind = "module"
max_fairness = 2
ignore = ["unbound", "exotic"]
```

Change these settings only before the first run. Add categories to `ignore` to
exclude their forms:

| Category | Enables |
| --- | --- |
| `action` | Action forms, including post-assignment guards that read primed variables. |
| `temporal` | The property section and forms such as `[]`, `<>`, `~>`, `[][A]_v`, `<><<A>>_v`, `WF` and `SF`. This category also includes `ENABLED`, which may appear in state predicates such as `Inv`. |
| `fairness` | `WF` and `SF` inside formulas. |
| `exotic` | `-+->`, `\EE`, `\AA` and `\cdot`. Ignored by default because checker support is limited. |

Ignoring `temporal` turns off property generation but still allows post-assignment
guards if `action` is enabled. To generate temporal properties without fairness,
set `max_fairness = 0` to omit the assumptions in `Spec` and add `fairness` to
`ignore` to keep `WF` and `SF` out of `Prop`.

An `expr` input has no generated state variables and does not generate a temporal
property. It can still use `ENABLED` on a constant action.

## 2. What a generated module contains

```tla
Next == \/ step < 5 /\ guards /\ assignments /\ step' = step + 1 /\ postGuards
        \/ ...
        \/ UNCHANGED <<var0, var1, step>>
Inv == ...
Fairness == WF_<<var0>>(var0' > var0)  \* TRUE if there are no assumptions
Spec == Init /\ [][Next]_<<var0, var1, step>> /\ Fairness
Prop == (var0 = 0) ~> (var0 > 0)
Liveness == Fairness => Prop
```

- **Post-assignment guards** follow `step' = step + 1`. Every primed variable
  they mention has already been assigned.
- **The step guard and the stuttering disjunct** bound the number of steps
  that can change the state. Every state may stutter, even at `step = max_steps`.
  The explicit `UNCHANGED` disjunct gives Apalache the stuttering transitions
  that TLC allows through `[][Next]_vars`.
- **The property** can contain temporal operators nested in Boolean connectives,
  `IF` branches, `CASE` arms, `LET` bodies and quantifiers. Actions can occur
  inside forms such as `[][A]_v`, `<><<A>>_v`, `WF` and `SF`.

Run `fuzztla print --spec` to see these definitions. Without a temporal check,
`Prop` may still be defined as a placeholder, so the presence of the name alone
does not mean a checker was asked to evaluate it.

## 3. What each checker is asked

| | Without a property | With a property |
| --- | --- | --- |
| TLC configuration | `SPECIFICATION Spec`, `INVARIANT Inv` | adds `PROPERTY Prop` |
| Apalache arguments | `--init=Init --next=Next --inv=Inv --length=N` | adds `--temporal=Liveness` and uses `--length=N+1` |

Here `N` is the module's step bound (`[generator] max_steps` for a `module`
input). Every transition other than stuttering advances the step counter. A
lasso therefore needs at most `N` steps to reach the state that repeats, plus
one step to close the loop. Apalache needs that extra step to find violations
that stutter at the bound.

TLC applies fairness through `Spec`. `Liveness == Fairness => Prop` expresses
for Apalache that the property is required only on fair behaviors; it does not
make Apalache support `WF` or `SF`. Without fairness assumptions, the obligation
reduces to `Prop`. Both checkers run with deadlock checking disabled.

This table describes a `pbt` module. [Temporal metamorphic testing](metamorphic-testing.md#7-temporal-properties)
checks the original and rewritten properties in separate runs. [Graph-based testing](graph-based-testing.md#6-limitations)
does not check the generated property, even when `[graph] properties = true`.
An optional [generic checker](generic-checker.md) can participate if its
configuration supports property checking.

## 4. Interpreting results

A checker can report a `counterexample` to a temporal property even when `Inv`
holds in every reachable state. A liveness violation typically appears as a
lasso: a finite prefix followed by a loop. With [counterexample replay](counterexample-replay.md),
FuzzTLA checks that a recorded lasso is a behavior of the module, not that it
violates the original property again.

Not every well-formed property is supported. Apalache can reject `ENABLED`,
`WF` and `SF`; TLC can reject certain temporal nestings or report errors on
constant properties. An unsupported construct is not a counterexample. See
[triage](inspecting.md#triage) to distinguish known limitations from new results.

## 5. Shapes TLC cannot check

The generator follows the TLA<sup>+</sup> level rules of *Specifying Systems*.
SANY checks the rendered source before the checkers run, but accepting a formula
is not the same as supporting it for model checking. TLC can reject, for example,
a temporal formula under `<=>` or in a `CASE` arm. The shipped
[known-defect signatures](known-defect-signatures.md#7-shipped-database) quarantine
some such shapes before they reach the checkers. See the
[temporal conformance report](../../conformance/tlc-temporal-formula-limits.md)
for the tested forms and their results.

## Background

[ADR 0007](../decisions/0007-levels-and-temporal-properties.md) records the design
and the checker measurements behind it.
