---- MODULE FairnessSubscript ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = <<1, 2>>[x]
Spec == Init /\ [][Next]_x
Prop == WF_(<<1, 2>>[x])(x' > 5)
====
