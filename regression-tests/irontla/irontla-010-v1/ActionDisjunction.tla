---- MODULE ActionDisjunction ----
EXTENDS Integers, Sequences
VARIABLE x
RECURSIVE AllPositive(_)
AllPositive(S) == S = {} \/ (LET y == CHOOSE e \in S : TRUE IN y > 0 /\ AllPositive(S \ {y}))
Init == x = 0
Next == x < 2 /\ x' = x + 1 /\ (TRUE \/ <<1>>[2] = 1)
Inv == TRUE
====
