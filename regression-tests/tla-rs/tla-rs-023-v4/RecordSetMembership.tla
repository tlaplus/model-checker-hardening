---- MODULE RecordSetMembership ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == <<1, 2>> \notin [{1} -> {<<1>>[2]}]
====
