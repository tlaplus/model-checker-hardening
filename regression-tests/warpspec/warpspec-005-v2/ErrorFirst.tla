---- MODULE ErrorFirst ----
EXTENDS Integers
VARIABLE x
Init == x \in 1..3
Next == UNCHANGED x
Inv == IF x = 1 THEN <<1>>[2] = 1 ELSE TRUE
Inv2 == x = 1
====
