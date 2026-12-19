---- MODULE ExceptApply ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == LET g == [<<1, 2>> EXCEPT ![0] = 5] IN g[1] = 1
====
