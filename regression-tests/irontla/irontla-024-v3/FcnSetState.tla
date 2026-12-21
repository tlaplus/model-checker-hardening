---- MODULE FcnSetState ----
EXTENDS Integers
VARIABLE x
Init == x = <<[Nat -> {1}]>>
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == TRUE
====
