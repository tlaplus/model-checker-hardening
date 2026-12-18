---- MODULE InfiniteFinite ----
EXTENDS Integers, FiniteSets
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == IsFiniteSet(Nat) => FALSE
====
