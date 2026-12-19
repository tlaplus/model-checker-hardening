---- MODULE FuzzInput ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == ENABLED UNCHANGED (x + 1)
====
