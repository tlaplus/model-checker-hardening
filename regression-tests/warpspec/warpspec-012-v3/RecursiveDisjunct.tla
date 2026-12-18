---- MODULE RecursiveDisjunct ----
EXTENDS Integers
VARIABLES b, x
RECURSIVE AllPos(_)
AllPos(S) == S = {} \/ (LET e == CHOOSE y \in S : TRUE IN e > 0 /\ AllPos(S \ {e}))
NotRec(S) == S = {} \/ (CHOOSE y \in S : TRUE) > 0
Init == b = TRUE /\ x = 0
Next == x < 2 /\ ((IF b THEN {} ELSE {2}) = {} \/ (CHOOSE y \in (IF b THEN {} ELSE {2}) : TRUE) > 0) /\ x' = x + 1 /\ b' = b
Inv == TRUE
====
