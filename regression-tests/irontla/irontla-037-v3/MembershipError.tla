---- MODULE MembershipError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x \notin {5} \cap {<<1>>[2]}
====
