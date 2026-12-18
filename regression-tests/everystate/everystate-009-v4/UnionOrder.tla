---- MODULE UnionOrder ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == <<1, UNION {{Int, {1}}}>>[1] = 1
====
