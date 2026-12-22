---- MODULE SelectedElement ----
EXTENDS Integers
VARIABLE x
Init == x = <<<<1>>[2], 1>>[2]
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
