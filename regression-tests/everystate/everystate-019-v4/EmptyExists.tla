---- MODULE EmptyExists ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == (\E q \in {} : x = q) ~> (x = 1 /\ Head(<<>>) = x)
====
