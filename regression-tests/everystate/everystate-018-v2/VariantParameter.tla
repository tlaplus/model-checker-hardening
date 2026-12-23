---- MODULE VariantParameter ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
F(v) == LET r[t \in {1}] == VariantTag(v) IN r[1]
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == F(Variant("B", <<1>>[2])) = "B"
====
