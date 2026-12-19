---- MODULE BoxActionStutter ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 1
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == [][<<TRUE>>[x - 1]]_(x > 100)
====
