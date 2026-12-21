---- MODULE BoundSegv ----
EXTENDS Integers, Variants
VARIABLE x
F(n) == [k \in {n} |-> k][n]
Init == x = 0
Next == \E p \in {IF F(VariantFilter("A", {TRUE, Variant("B", x)}) = {}) * 1 = 0 THEN 1 ELSE 2} : FALSE
====
