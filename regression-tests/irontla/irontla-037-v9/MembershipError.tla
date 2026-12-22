---- MODULE MembershipError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == [a |-> 9, b |-> 1] \notin [a : {1}, b : {<<1>>[2]}]
====
