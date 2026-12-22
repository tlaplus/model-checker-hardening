---- MODULE InfiniteProduct ----
EXTENDS Integers
VARIABLE x
Init == x = {} \X Int
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
====
