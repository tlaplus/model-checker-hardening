---- MODULE GuardDisjunct ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == (x = 7 \/ <<1>>[2] = 1) /\ x = 7 /\ x' = x + 1
====
