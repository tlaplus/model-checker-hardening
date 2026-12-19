---- MODULE InfiniteFinite ----
EXTENDS Integers, FiniteSets, Sequences
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == ~IsFiniteSet(Seq({1}))
====
