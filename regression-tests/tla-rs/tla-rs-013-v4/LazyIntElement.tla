---- MODULE LazyIntElement ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == \E f \in {[a \in Int |-> Head(<<>>)]} : x < 2 /\ x' = x + 1
====
