---- MODULE BoundSegv ----
EXTENDS Integers, Variants
VARIABLE x
F(n) == [k \in {n} |-> k][n]
Init == x = 0
Next == \E p \in {F(VariantFilter("A", {TRUE, Variant("B", x)}) = {}) * 1} : FALSE
====
