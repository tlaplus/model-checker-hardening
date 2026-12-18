---- MODULE EagerArg ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Op(a) == IF x > 5 THEN a ELSE TRUE
Inv == Op(<<1>>[2])
====
