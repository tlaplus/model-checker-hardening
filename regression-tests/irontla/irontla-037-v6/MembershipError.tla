---- MODULE MembershipError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x \in {y \in {0, 1, 2, 5} : y < 3 \/ <<1>>[2] = y}
====
