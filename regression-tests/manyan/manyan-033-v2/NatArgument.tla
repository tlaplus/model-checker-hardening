---- MODULE NatArgument ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == [e \in {Int} |-> x = 0][Int]
====
