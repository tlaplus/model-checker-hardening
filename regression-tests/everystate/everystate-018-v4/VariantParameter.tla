---- MODULE VariantParameter ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == LET v == Variant("B", <<1>>[2]) IN [t \in {1} |-> VariantTag(v)][1] = "B"
====
