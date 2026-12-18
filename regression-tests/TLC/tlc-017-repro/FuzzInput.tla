---- MODULE FuzzInput ----
EXTENDS Naturals
F == INSTANCE Functions
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == F!AntiFunction(<<1, 1>>) = F!Inverse(<<1, 1>>, {1, 2}, {1})
====
