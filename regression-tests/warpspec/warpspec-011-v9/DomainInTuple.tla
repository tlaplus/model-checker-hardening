---- MODULE DomainInTuple ----
EXTENDS Integers
VARIABLE x
Init == x = LET d == DOMAIN [a \in {1} |-> CHOOSE b \in {a} : FALSE] IN d
Next == x' = x
Inv == TRUE
====
