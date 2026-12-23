---- MODULE UnneededFairness ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == ~ENABLED <<FALSE>>_(<<10>>[2])
====
