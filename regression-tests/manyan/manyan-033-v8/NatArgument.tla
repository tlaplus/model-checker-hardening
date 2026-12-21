---- MODULE NatArgument ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == (CHOOSE f \in {[e \in {Nat} |-> 0]} : TRUE)[Nat] = 0
====
