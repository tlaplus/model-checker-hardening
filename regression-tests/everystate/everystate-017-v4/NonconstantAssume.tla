---- MODULE NonconstantAssume ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
ASSUME x' = x' \/ TRUE
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
