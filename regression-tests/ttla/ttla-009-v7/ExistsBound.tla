---- MODULE ExistsBound ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = FALSE
Next == UNCHANGED x
Inv == \A q \in <<>>[1] : x
====
