---- MODULE Incomparable ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == [e \in {Nat, {1}} |-> x = 0][{1}]
====
