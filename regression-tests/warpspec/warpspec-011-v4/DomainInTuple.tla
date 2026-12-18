---- MODULE DomainInTuple ----
EXTENDS Integers
VARIABLE x
Init == x = <<\A q \in DOMAIN [a \in {1} |-> CHOOSE b \in {a} : FALSE] : FALSE>>[1]
Next == x' = x
Inv == TRUE
====
