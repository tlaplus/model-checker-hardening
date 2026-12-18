---- MODULE FiniteFcnSet ----
EXTENDS Integers, FiniteSets
VARIABLE x
Init == x = {IsFiniteSet({[i \in Int |-> 1], [i \in {1} |-> 1]})}
Next == x' = {IsFiniteSet({[i \in Int |-> 1], [i \in Int |-> 2]})}
====
