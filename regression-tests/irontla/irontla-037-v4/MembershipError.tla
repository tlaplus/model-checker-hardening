---- MODULE MembershipError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x \in UNION {{x}, {<<1>>[2]}}
====
