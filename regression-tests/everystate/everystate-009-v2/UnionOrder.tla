---- MODULE UnionOrder ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == <<1, UNION {{1}, Nat}>>[1] = 1
====
