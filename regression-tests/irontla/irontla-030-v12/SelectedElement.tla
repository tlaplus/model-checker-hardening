---- MODULE SelectedElement ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == LET f == [y \in {1} |-> <<1>>[2]] IN DOMAIN f = {1}
====
