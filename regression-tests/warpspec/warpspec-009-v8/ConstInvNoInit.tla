---- MODULE ConstInvNoInit ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Inv == CHOOSE b \in BOOLEAN : FALSE
====
