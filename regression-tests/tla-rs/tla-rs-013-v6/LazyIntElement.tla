---- MODULE LazyIntElement ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == LET f == [a \in {n \in Int : Head(<<>>) = n} |-> a] IN x < 2 /\ x' = x + 1
====
