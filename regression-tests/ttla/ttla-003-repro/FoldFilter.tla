---- MODULE FoldFilter ----
EXTENDS Integers, Apalache
VARIABLE x
L(acc, e) == { f \in <<acc>>[1] : TRUE }
Init == x = 0
Next == UNCHANGED x
Inv == ApaFoldSeqLeft(L, {1}, <<1, 2>>) = {1}
====
