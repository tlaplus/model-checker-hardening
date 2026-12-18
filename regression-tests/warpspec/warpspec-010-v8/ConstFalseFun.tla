---- MODULE ConstFalseFun ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Inv == {[i \in {1} |-> 1], [i \in {2} |-> 2]} \subseteq {}
====
