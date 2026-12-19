---- MODULE PrimedCtorEnabled ----
EXTENDS Integers
VARIABLE x
Init == x = TRUE
Next == x' = ~x
Inv == ENABLED (LET f == [t \in {"T"} |-> x] IN f'["T"])
====
