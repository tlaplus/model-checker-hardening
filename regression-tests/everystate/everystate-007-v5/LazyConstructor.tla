---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE f
Init == f = [i \in {"1"} |-> FALSE]
Next == UNCHANGED f
Inv == DOMAIN (<<[i \in {1} |-> f["ZH"]]>>[1]) = {1}
====
