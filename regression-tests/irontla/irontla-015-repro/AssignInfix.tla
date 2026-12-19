---- MODULE AssignInfix ----
EXTENDS Integers
VARIABLE x
a := b == a = b
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == x := x
====
