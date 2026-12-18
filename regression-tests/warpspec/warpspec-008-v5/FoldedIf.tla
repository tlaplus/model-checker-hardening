---- MODULE FoldedIf ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = x
Spec == Init /\ [][Next]_x
Prop == ((IF FALSE = (1 /= x % x) THEN [](TRUE ~> FALSE) ELSE FALSE) ~> FALSE) ~> FALSE
====
