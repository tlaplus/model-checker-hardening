---- MODULE GuardDisjunct ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == (TRUE \/ <<1>>[2] = 1) /\ FALSE /\ x' = x + 1
====
