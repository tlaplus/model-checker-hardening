---- MODULE DomainInTuple ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Inv == <<DOMAIN [a \in {1} |-> CHOOSE b \in {a} : FALSE]>>[1] = {1}
====
