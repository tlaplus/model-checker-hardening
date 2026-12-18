---- MODULE RecursiveDisjunct ----
EXTENDS Integers
VARIABLES b, x
RECURSIVE AllPos(_)
AllPos(S) == S = {} \/ (LET e == CHOOSE y \in S : TRUE IN e > 0 /\ AllPos(S \ {e}))
NotRec(S) == S = {} \/ (CHOOSE y \in S : TRUE) > 0
Init == b = TRUE /\ x = 0
Next == x < 2 /\ x' = x + 1 /\ b' = b /\ AllPos(IF b THEN {1} ELSE {2})
Inv == TRUE
====
