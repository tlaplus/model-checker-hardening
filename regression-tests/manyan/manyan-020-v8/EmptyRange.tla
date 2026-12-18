---- MODULE EmptyRange ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = IF [Nat -> {}] \subseteq {} THEN 1 ELSE 2
Spec == Init /\ [][Next]_x
====
