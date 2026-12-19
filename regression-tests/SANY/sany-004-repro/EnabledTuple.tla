---- MODULE EnabledTuple ----
EXTENDS Integers
VARIABLE x

Init == x = 0
Next == x' = 1 - x
Spec == Init /\ [][Next]_x

Inv == << [<< ENABLED <<x' = 1 - x>>_x >> EXCEPT ![1] = FALSE] >> \in {<<<<FALSE>>>>}
====
