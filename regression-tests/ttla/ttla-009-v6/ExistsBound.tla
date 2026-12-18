---- MODULE ExistsBound ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = FALSE
Next == UNCHANGED x
Inv == \E q \in <<>>[1] : q = 1
====
