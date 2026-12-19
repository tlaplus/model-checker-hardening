---- MODULE LazyVariant ----
EXTENDS Integers, Sequences, Variants
VARIABLE f
Init == f = [i \in {"1"} |-> FALSE]
Next == UNCHANGED f
Inv == VariantGetOrElse("U", <<Variant("T", f["ZH"])>>[1], 0) = 0
====
