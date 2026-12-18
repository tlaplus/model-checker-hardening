---- MODULE EmptyBound ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == \A a \in {} : \A b \in <<1, 2>>[x + 3] : FALSE
====
