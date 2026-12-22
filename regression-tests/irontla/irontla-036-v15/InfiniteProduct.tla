---- MODULE InfiniteProduct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ ((\E p \in {} \X Int : x' = 5) \/ x' = x + 1)
Spec == Init /\ [][Next]_x
====
