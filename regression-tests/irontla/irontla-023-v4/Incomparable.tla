---- MODULE Incomparable ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == {TRUE, [B |-> x]} # {}
====
