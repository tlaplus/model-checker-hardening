---- MODULE PrimedCtorEnabled ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == x' = ~x
Inv == ENABLED ([t \in {1} |-> x]'[1])
====
