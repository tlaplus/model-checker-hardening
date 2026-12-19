---- MODULE SetCollision ----
EXTENDS Integers
VARIABLE x
Init == x \in {{32, 222}, {121, 137}}
Next == UNCHANGED x
Inv == x # {121, 137}
====
