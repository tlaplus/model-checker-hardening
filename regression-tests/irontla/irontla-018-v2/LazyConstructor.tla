---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]
Inv == DOMAIN <<1, [i \in {1} |-> <<>>[x]]>>[2] = {1}
====
