---- MODULE FcnSetState ----
EXTENDS Integers
VARIABLE x
Init == x = <<Int>>
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == TRUE
====
