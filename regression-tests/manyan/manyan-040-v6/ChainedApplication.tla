---- MODULE ChainedApplication ----
EXTENDS Integers, Sequences
VARIABLE x
F == [j \in {<<1>>} |-> <<1>>]
H == [i \in {1} |-> Head(<<>>)]
Init == x = 0
Next == x' = Head([j \in {<<1>>} |-> <<1>>][[i \in {1} |-> Head(<<>>)]])
Spec == Init /\ [][Next]_x
====
