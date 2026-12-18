---- MODULE GuardDisjunct ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == IF x = 0 \/ <<1>>[2] = 1 THEN x = 7 /\ x' = x + 1 ELSE FALSE
====
