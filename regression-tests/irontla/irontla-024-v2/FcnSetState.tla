---- MODULE FcnSetState ----
EXTENDS Integers
VARIABLE x
Init == x = {[Int -> {3}]}
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == TRUE
====
