---- MODULE SplitBound ----
EXTENDS Integers, FiniteSets
RECURSIVE Pow(_)
Pow(S) == IF S = {} THEN {{}}
          ELSE LET e == CHOOSE y \in S : TRUE
                   P == Pow(S \ {e})
               IN P \cup {T \cup {e} : T \in P}
VARIABLE x
Init == x = CHOOSE y \in {1} : FALSE
Next == \E p \in Pow(1..22) : x' = 1
====
