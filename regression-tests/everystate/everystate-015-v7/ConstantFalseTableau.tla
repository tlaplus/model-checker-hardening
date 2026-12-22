---- MODULE ConstantFalseTableau ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = <<1>>[x + 1]
Spec == Init /\ [][Next]_x
Prop == IF FALSE THEN <>FALSE ELSE FALSE
====
