---- MODULE FoldedIf ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Spec == Init /\ [][Next]_x
Prop == (x % x = 0) ~> FALSE
====
