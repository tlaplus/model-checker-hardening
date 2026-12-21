---- MODULE ChainedApplication ----
EXTENDS Integers, Sequences
VARIABLE x
F == [j \in {<<1>>} |-> <<1>>]
H == [i \in {1} |-> Head(<<>>)]
Init == x = 0
Next == x' = [j \in {<<1>>} |-> <<1>>][[i \in {1} |-> 2 ^ (x - 1)]][1]
Spec == Init /\ [][Next]_x
====
