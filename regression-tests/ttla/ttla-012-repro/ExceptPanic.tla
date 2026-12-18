---- MODULE ExceptPanic ----
EXTENDS Integers
VARIABLE x
PS(S) ==
  LET ps[T \in SUBSET S] ==
        IF T = {} THEN {{}}
        ELSE LET y == CHOOSE z \in T : TRUE
             IN ps[T \ {y}] \cup {U \cup {y} : U \in ps[T \ {y}]}
  IN ps[S]
f == [[a \in {{{1}}} |-> 1] EXCEPT ![PS({Int})] = 2]
Init == x = 0
Next == \E p \in {f[{1, 2}]} : x' = x
Spec == Init /\ [][Next]_x
====
