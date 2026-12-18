---- MODULE ConstFalseFun ----
EXTENDS Integers
VARIABLE x
Init == x = CHOOSE b \in BOOLEAN : FALSE
Next == x' = x
Inv == {1} = {}
====
