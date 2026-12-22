---- MODULE ConstantBeforeSearch ----
EXTENDS Integers
VARIABLE x
Init == x \in {}
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == (CHOOSE y \in {} : TRUE) = 1
====
