---- MODULE RecordSetMembership ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [c |-> 9] \notin [a : {<<1>>[2]}]
====
