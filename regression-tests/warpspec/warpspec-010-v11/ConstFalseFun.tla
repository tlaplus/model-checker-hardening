---- MODULE ConstFalseFun ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Inv == ~([i \in {1} |-> 1] \in {[i \in {1} |-> 1]})
====
