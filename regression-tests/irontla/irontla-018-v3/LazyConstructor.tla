---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]
Inv == VariantTag(<<Variant("T", <<>>[x]), "">>[1]) = "T"
====
