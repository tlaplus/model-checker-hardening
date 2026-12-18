---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]
Inv == LenOf(VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)) = 3
====
