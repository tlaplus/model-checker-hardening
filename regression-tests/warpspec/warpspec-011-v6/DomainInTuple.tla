---- MODULE DomainInTuple ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Inv == <<DOMAIN [a \in {x} |-> CHOOSE b \in {a} : FALSE]>>[1] = {0}
====
