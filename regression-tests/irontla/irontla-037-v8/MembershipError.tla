---- MODULE MembershipError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == <<9, 1>> \notin {1} \X {<<1>>[2]}
====
