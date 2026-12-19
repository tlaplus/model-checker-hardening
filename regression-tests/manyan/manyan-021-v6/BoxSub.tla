---- MODULE BoxSub ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == x = 0 => <>[][x >= 0]_(Head(<<>>))
====
