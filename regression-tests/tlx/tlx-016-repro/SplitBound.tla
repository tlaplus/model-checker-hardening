---- MODULE SplitBound ----
EXTENDS Integers, FiniteSets
RECURSIVE Pow(_)
Pow(S) == IF S = {} THEN {{}}
          ELSE LET e == CHOOSE y \in S : TRUE
                   P == Pow(S \ {e})
               IN P \cup {T \cup {e} : T \in P}
VARIABLE x
Init == x \in {}
Next == \E p \in Pow(1..22) : x' = Cardinality(p)
====
