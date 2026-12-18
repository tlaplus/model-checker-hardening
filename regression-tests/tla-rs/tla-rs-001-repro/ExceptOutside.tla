---- MODULE ExceptOutside ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == [<<10, 20>> EXCEPT ![x + 3] = 30] = <<10, 20>>
====
