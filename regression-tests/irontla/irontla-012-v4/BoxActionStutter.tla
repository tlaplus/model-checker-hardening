---- MODULE BoxActionStutter ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 1
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == [][x' = x]_(x > 100)
====
