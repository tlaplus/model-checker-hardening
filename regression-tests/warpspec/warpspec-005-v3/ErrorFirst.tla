---- MODULE ErrorFirst ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' \in {1, 2}
Inv == IF x = 1 THEN <<1>>[2] = 1 ELSE x # 2
====
