---- MODULE ConstTuple ----
EXTENDS Naturals, Sequences
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
P == x = 0 /\ "B" \notin DOMAIN [t \in {"A"} |-> <<1 \div 0>>[1]]
====
