---- MODULE ConstFalseFun ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Inv == {[a |-> [i \in {1} |-> 1]]} = {}
====
