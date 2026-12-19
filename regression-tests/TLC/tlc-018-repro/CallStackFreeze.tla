---- MODULE CallStackFreeze ----
EXTENDS Naturals, Sequences
CONSTANT N
VARIABLE x
G == [k \in {x} |-> Head(<<>>)]
H == [k \in 1..N |-> k + x]
F == [s \in {1} |-> <<G, H>>]
Init == x = 0
Next == x' = F[2]
====
