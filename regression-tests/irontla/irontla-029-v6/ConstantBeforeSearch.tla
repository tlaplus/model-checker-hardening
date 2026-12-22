---- MODULE ConstantBeforeSearch ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x = 1
Prop == <<1>>[2] = 1 /\ <>(x = 1)
====
