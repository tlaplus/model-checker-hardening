---- MODULE ConstInvNoInit ----
EXTENDS Integers
VARIABLE x
Init == x \in {1} \ {1}
Next == x' = x
Inv == <<1>>[2] = 1
====
