---- MODULE SelectedElement ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == DOMAIN [y \in {1} |-> <<1>>[2]] = {1}
====
