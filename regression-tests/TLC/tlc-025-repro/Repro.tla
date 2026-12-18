---- MODULE Repro ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == (x < 3 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x /\ WF_x(Next)
Prop == <>(IF x > 5 THEN Head(<<>>) = 1 ELSE x = 3)
====
