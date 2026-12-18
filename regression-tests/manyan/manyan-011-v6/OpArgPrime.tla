---- MODULE OpArgPrime ----
EXTENDS Naturals, Apalache
VARIABLE x
Id(a) == a
Ap(Op(_), v) == Op(v)
Init == x = 0
Next == Ap(Id, x' = 1 - x)
Spec == Init /\ [][Next]_x
F(acc, e) == acc
P == ENABLED ApaFoldSeqLeft(F, x' = x, <<1>>)
====
