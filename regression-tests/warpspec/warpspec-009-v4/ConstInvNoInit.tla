---- MODULE ConstInvNoInit ----
EXTENDS Integers
VARIABLE x
Init == x \in {}
Next == x' = x
Inv == CASE FALSE -> TRUE
====
