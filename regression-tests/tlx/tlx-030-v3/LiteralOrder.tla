---- MODULE LiteralOrder ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Big == 2147483648
Prop == [](x >= 0) /\ FALSE
====
