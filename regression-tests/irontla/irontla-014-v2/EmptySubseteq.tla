---- MODULE EmptySubseteq ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == {<<1>>[x + 2]} \cap {} = {}
====
