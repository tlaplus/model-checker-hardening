---- MODULE LargeTableau ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
P == Head(<<>>) = x
Q == x >= 0
Prop == ((\A q \in {1, 2} : <>P ~> Q) ~> FALSE) ~> Q
====
