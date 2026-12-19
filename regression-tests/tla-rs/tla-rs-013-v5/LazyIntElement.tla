---- MODULE LazyIntElement ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == \E f \in {[a \in {n \in 1..3 : Head(<<>>) = n} |-> a]} : x < 2 /\ x' = x + 1
====
