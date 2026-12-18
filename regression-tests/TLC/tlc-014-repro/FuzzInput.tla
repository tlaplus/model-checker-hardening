---- MODULE FuzzInput ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (x < 3 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == [](~(~([](x >= 0))))
====
