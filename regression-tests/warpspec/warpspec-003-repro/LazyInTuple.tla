---- MODULE LazyInTuple ----
EXTENDS Integers, TLC
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = <<x + 1, [t \in BOOLEAN |-> (1 :> 1)[2]]>>[1]
Inv == TRUE
====
