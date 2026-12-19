---- MODULE EagerArg ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Act(a) == x' = x + 1
Next == x < 2 /\ Act(<<1>>[2])
Op(a) == TRUE
Inv == Op(<<1>>[x + 2])
====
