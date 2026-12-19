---- MODULE ConstProduct ----
EXTENDS Integers
VARIABLE x
Init == x = 1
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == [b \in {1} |-> x][1] * 2 = 0
====
