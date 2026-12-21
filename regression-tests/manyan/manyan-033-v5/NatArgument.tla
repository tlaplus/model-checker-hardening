---- MODULE NatArgument ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == [[e \in {Nat} |-> x] EXCEPT ![Nat] = 0][Nat] = 0
====
