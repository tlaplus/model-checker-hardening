---- MODULE FairFirst ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = CASE x > 5 -> 1
Spec == Init /\ [][Next]_x /\ WF_FALSE(<<{1}, {2}>>[x] = {})
Prop == <>TRUE
====
