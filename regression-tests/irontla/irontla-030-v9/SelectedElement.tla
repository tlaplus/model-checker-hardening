---- MODULE SelectedElement ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [A |-> <<1>>[2], B |-> 1].B = 1
====
