---- MODULE FoldFilter ----
EXTENDS Integers, Apalache
VARIABLE x
L(acc, e) == { f \in <<acc>>[1] : TRUE }
Init == x = ApaFoldSeqLeft(L, {1}, <<1, 2>>)
Next == UNCHANGED x
Inv == TRUE
====
