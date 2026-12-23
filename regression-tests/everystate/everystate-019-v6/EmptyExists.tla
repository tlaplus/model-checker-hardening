---- MODULE EmptyExists ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == (IF 1 = 2 THEN x = 1 ELSE FALSE) ~> (Head(<<>>) = x)
====
