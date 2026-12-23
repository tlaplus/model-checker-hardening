---- MODULE NonconstantAssume ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
ASSUME \A q \in {} : x = q
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
