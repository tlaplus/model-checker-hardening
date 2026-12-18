---- MODULE UnionOrder ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == [a |-> 1, b |-> UNION {{Int, {1}}}].a = 1
====
