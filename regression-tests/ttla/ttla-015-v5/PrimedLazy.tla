---- MODULE PrimedLazy ----
EXTENDS Integers
VARIABLE x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ y' = y /\ [a |-> [t \in {1} |-> x], b |-> 1]'["b"] = 1
Spec == Init /\ [][Next]_<<x, y>>
Inv == ENABLED ([a |-> [t \in {1} |-> x], b |-> 1]'["b"] = 1)
====
