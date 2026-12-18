---- MODULE EmptyBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == { a + b : a \in {}, b \in (CASE x > 5 -> {1}) } = {}
====
