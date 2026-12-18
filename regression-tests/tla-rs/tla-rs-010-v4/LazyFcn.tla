---- MODULE LazyFcn ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == LET f == [i \in {1} |-> <<>>[x]] IN DOMAIN f = {1}
====
