---- MODULE FoldLower ----
EXTENDS Integers, FiniteSets, Apalache
RECURSIVE FoldSet(_, _, _)
FoldSet(Op(_, _), v, S) ==
    IF S = {} THEN v ELSE LET e == CHOOSE z \in S : TRUE IN FoldSet(Op, Op(v, e), S \ {e})
SetSum(S) == LET Plus(a, b) == a + b IN FoldSet(Plus, 0, S)
Closure(R) ==
    LET tc[k \in 0..Cardinality(R)] ==
            IF k = 0 THEN R
            ELSE LET prev == tc[k - 1]
                 IN prev \cup {<<p[1][1], p[2][2]>> : p \in {p \in prev \X R : p[1][2] = p[2][1]}}
    IN tc[Cardinality(R)]
VARIABLE x, y
Init == x = FALSE /\ y = {1, 2, 3}
Step(acc, e) == Closure({IF SetSum(y) = 1 THEN <<"d", "d">> ELSE <<"e", "e">>} \cap acc)
Next == y' \in {{1}, {2}} /\ x' = (ApaFoldSet(Step, {<<"a", "a">>}, {1, 2}) = {})
Inv == x
====
