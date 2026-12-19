---- MODULE FiniteFcnSet ----
EXTENDS Integers, FiniteSets
VARIABLE x
Init == x = {}
Next == x' = {IsFiniteSet({[i \in Int |-> 1], [i \in Int |-> 2]})}
====
