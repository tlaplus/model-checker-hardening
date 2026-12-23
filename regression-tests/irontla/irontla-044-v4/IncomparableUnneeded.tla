---- MODULE IncomparableUnneeded ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == 1 \in {1} \cup UNION {Int, {1}}
====
