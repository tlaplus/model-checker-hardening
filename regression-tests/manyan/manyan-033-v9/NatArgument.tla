---- MODULE NatArgument ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == LET f == [e \in {Nat} |-> x = 0] IN f[Nat]
====
