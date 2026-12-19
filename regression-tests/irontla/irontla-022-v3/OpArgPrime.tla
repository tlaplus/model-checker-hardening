---- MODULE OpArgPrime ----
EXTENDS Naturals
VARIABLE x
Id(a) == a
Ap(Op(_), v) == Op(v)
Init == x = 0
Next == x' = 1 - x
Spec == Init /\ [][Next]_x
P == ENABLED Ap(Id, x' = x)
====
