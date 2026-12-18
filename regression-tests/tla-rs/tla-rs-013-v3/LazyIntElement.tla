---- MODULE LazyIntElement ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == \E s \in {{n \in Int : Head(<<>>) = n}} : x < 2 /\ x' = x + 1
====
