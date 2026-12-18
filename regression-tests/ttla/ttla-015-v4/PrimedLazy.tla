---- MODULE PrimedLazy ----
EXTENDS Integers
VARIABLE x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ [a |-> [t \in {1} |-> x], b |-> 1]'["b"] = 1 /\ x' = x + 1 /\ y' = y
Spec == Init /\ [][Next]_<<x, y>>
Inv == ENABLED ([a |-> [t \in {1} |-> x], b |-> 1]'["b"] = 1)
====
