---- MODULE ConstInvNoInit ----
EXTENDS Integers
VARIABLE x
Init == x \in {}
Next == x' = x
Inv == CHOOSE b \in BOOLEAN : FALSE
====
