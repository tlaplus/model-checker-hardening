---- MODULE EagerArg ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Op(a) == TRUE
Inv == LET a == <<1>>[2] IN TRUE
====
