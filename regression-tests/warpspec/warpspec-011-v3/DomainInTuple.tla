---- MODULE DomainInTuple ----
EXTENDS Integers
VARIABLE x
Init == x = <<1 \in DOMAIN [a \in {1} |-> CHOOSE b \in {a} : FALSE]>>[1]
Next == x' = x
Inv == TRUE
====
