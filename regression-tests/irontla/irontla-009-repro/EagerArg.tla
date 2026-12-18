---- MODULE EagerArg ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Op(a) == TRUE
Inv == Op(<<1>>[x + 2])
====
