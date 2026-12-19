---- MODULE ConstInvNoInit ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {}
Next == x' = x
Inv == Head(<<>>) = 1
====
