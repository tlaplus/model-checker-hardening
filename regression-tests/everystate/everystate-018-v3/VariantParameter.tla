---- MODULE VariantParameter ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
F(v) == [t \in {1} |-> VariantGetOrElse("A", v, 5)][1]
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == F(Variant("B", <<1>>[2])) = 5
====
