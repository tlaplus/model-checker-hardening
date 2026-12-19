---- MODULE UnionInit ----
EXTENDS Integers
VARIABLE x
Init == x \in {1} \union (Int \ {0})
Next == UNCHANGED x
Inv == x # 1
====
