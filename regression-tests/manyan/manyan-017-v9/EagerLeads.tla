---- MODULE EagerLeads ----
EXTENDS Integers, Sequences
VARIABLES x, b
Init == x = 0 /\ b = FALSE
Next == x < 2 /\ x' = x + 1 /\ b' = FALSE
Spec == Init /\ [][Next]_<<x, b>>
Prop == [](b /\ (Head(<<>>) = x)) ~> FALSE
====
