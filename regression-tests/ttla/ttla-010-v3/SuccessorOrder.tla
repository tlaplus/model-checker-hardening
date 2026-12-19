---- MODULE SuccessorOrder ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == (x' = <<>>[1]) \/ (x' = x + 1)
Inv == x < 1
====
