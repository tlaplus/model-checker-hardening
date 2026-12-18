---- MODULE PrimedCtorEnabled ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == x' = ~x
Inv == ENABLED ([r |-> x]'.r)
====
