---- MODULE FoldApplied ----
EXTENDS Integers, Sequences
VARIABLE x
RECURSIVE Fold(_, _)
Fold(v, S) == IF S = {} THEN v ELSE Fold(v, S \ {CHOOSE y \in S : TRUE})
F == [i \in {1} |-> CASE 1 > 2 -> 1]
Init == x = 0
Next == x' = x
Spec == Init /\ [][Next]_x
Inv == Fold([i \in {1} |-> TRUE], {{F}})[1]
====
