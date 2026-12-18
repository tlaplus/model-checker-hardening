---- MODULE ExceptApply ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == [[a |-> 1] EXCEPT !.b = 2].a = 1
====
