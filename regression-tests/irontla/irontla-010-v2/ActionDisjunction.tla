---- MODULE ActionDisjunction ----
EXTENDS Integers, Sequences
VARIABLE x
RECURSIVE AllPositive(_)
AllPositive(S) == S = {} \/ (LET y == CHOOSE e \in S : TRUE IN y > 0 /\ AllPositive(S \ {y}))
Init == x = 0 /\ (TRUE \/ <<1>>[2] = 1)
Next == x < 2 /\ x' = x + 1 /\ AllPositive({1, 2})
Inv == TRUE
====
