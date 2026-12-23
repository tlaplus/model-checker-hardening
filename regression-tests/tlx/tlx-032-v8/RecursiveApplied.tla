---- MODULE RecursiveApplied ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
RECURSIVE R(_, _)
R(v, S) == IF S = {} THEN v ELSE R(v, S \ {CHOOSE y \in S : TRUE})
F == [i \in {1} |-> <<1>>[2]]
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == R(<<TRUE>>, {{<<F>>}}) = <<TRUE>>
====
