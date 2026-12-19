---- MODULE ExistsBound ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = FALSE
Next == UNCHANGED x
Inv == \E q \in (CASE x -> {1}) : x
====
