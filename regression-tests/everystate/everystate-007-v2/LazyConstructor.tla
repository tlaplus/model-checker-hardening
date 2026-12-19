---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE f
Init == f = [i \in {"1"} |-> FALSE]
Next == UNCHANGED f
Inv == LET g == [i \in {1} |-> f["ZH"]] IN DOMAIN g = {1}
====
