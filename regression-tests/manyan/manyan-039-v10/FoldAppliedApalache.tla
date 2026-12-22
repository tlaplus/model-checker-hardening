---- MODULE FoldAppliedApalache ----
EXTENDS Integers, Apalache
VARIABLE x
Init == x = 0
Next == x' = x
Spec == Init /\ [][Next]_x
Inv == (LET K(p, q) == p IN ApaFoldSet(K, <<FALSE>>, {{[i \in {1} |-> CASE 1 > 2 -> 1]}}))[1]
====
