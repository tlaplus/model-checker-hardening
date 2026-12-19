---- MODULE DomainInTuple ----
EXTENDS Integers
VARIABLE x
Init == x = [f |-> DOMAIN [a \in {1} |-> CHOOSE b \in {a} : FALSE]].f
Next == x' = x
Inv == TRUE
====
