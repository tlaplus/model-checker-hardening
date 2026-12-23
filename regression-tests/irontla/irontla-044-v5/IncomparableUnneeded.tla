---- MODULE IncomparableUnneeded ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [i \in {1, 2} |-> UNION {Int, {1}}] # <<>>
====
