---- MODULE NonconstantAssume ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Q == x >= 0
ASSUME TRUE \/ Q
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
====
