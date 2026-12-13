# Integer outside TLC's supported range

Observed share: 0.41% of aggregator deviations; TLC failed and Apalache passed.

TLC stores integers in a Java `int` and rejects values outside the signed
32-bit range. Apalache's integer encoding is not restricted to that range.

## Representative MWE

```tla
---- MODULE IntegerOutsideTlcRange ----
EXTENDS Integers
VARIABLE
\* @type: Int;
result
Init == result = 2147483648
Next == UNCHANGED result
Inv == TRUE
====
```

TLC reports `TLC_INTEGER_TOO_BIG`; Apalache accepts the value. Corpus3 also
contains three exponentiations that overflow TLC's integer representation, and
corpus8 adds a multiplication (`Overflow when computing -657264081*84`); they
produce the same capability difference. The overflow is reported for whichever
operator computes the out-of-range result, so the triage signature matches the
`Overflow when computing` prefix rather than one operator. This is a known
TLC capability limit, confirmed by the corpus.

## WarpSpec

WarpSpec reads an integer literal outside TLC's range as its value: a state may hold
`2147483648`, and a constant comparison with `9223372036854775807` evaluates. TLC rejects
both literals. Arithmetic that leaves the 32-bit range fails in both tools, and WarpSpec
refuses a state holding `9223372036854775807`, which does not fit its inferred encoding. In
corpus98-warpspec, TLC failed with "TLC can't handle a number this big" on 170 aggregator
deviations: WarpSpec passed 68, such as `00595e0b` with `2147483648 >= Head(<<1, 2, 3>>)` in
`Next`, and reported a counterexample on 102, such as `049374ae`.

Each row is a module with `VARIABLE x` and `EXTENDS Integers`. WarpSpec `6ba9097`
(praveenperera/warpspec `6ba9097e5be6`) and `0fe8c526abf3` give the same results except
in the `Inv` row with `+`, where `6ba9097` refuses with exit 1 and `0fe8c52` exits 76; TLC is
`faafd17`.

| `Init` | `Next` | `Inv` | TLC | WarpSpec |
| --- | --- | --- | --- | --- |
| `x = 2147483648` | `UNCHANGED x` | `TRUE` | exit 255, number too big | exit 0 |
| `x = 0` | `UNCHANGED x` | `9223372036854775807 > 0` | exit 255, number too big | exit 0 |
| `x = 9223372036854775807` | `UNCHANGED x` | `TRUE` | exit 255, number too big | exit 1, refused |
| `x = 2147483647 + 1` | `UNCHANGED x` | `TRUE` | exit 75, overflow | exit 1, refused |
| `x = 0` | `UNCHANGED x` | `2147483647 + 1 > 0` | exit 75, overflow | exit 1 or 76 |
| `x = 2147483647` | `x' = x + 1` | `TRUE` | exit 255, overflow | exit 75, encoding overflow |

WarpSpec `3ba4f18` (`3ba4f184237c3b3e96182acbe61adf54e111a912`) follows TLC on every row when
asked: with `--tlc-ints`, and always under `warpspec tlc`, its TLC-compatible command line, it
exits as TLC does, with TLC's message. `warpspec check` without the flag still exits 0 on the
first two rows, 1 on the third and 75 on the last; it exits 75 on the fourth and fifth, as TLC
does. TLC `5073dc5`.

corpus106-warpspec-gpu ran WarpSpec v0.4.0 (`67b6b00dcc2d50fd059a29d8ca277471787706e9`) as
`warpspec check --gpu` without `--tlc-ints`, against TLC `308bdb6`: 290 aggregator deviations,
150 passes and 140 counterexamples, hold a literal such as `2147483648`. Rerun on the CPU with
`--cpu-backend jit --tlc-ints`, WarpSpec exits 255 on all 290 with "TLC can't handle a number
this big", as TLC does.
