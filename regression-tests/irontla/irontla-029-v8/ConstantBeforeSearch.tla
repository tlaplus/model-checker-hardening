---- MODULE ConstantBeforeSearch ----
EXTENDS Integers
VARIABLE x
Init == x = <<1>>[2]
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == CASE FALSE -> TRUE
====
