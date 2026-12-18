---- MODULE ConstTuple ----
EXTENDS Naturals, Sequences
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
P == "B" \notin DOMAIN [t \in {"A"} |-> (CHOOSE b \in {<<1>>} : FALSE)[1]]
====
