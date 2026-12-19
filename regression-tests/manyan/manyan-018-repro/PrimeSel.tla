---- MODULE PrimeSel ----
EXTENDS Integers
VARIABLES x, y
G == <<[t \in {1} |-> x]>>[1]
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ y' = G'[1]
Spec == Init /\ [][Next]_<<x, y>>
Inv == y = x
====
