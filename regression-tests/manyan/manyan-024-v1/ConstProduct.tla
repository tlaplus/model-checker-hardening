---- MODULE ConstProduct ----
EXTENDS Integers
VARIABLE x
Init == x = 1
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == 2 * [b \in {1} |-> x][1] = 0
====
