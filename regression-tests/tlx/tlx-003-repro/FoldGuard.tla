---- MODULE FoldGuard ----
EXTENDS Integers, Apalache
VARIABLE x
L(a, b) == a
Init == x = 0
Next == ApaFoldSet(L, TRUE, {1, 2}) /\ x' = x
====
