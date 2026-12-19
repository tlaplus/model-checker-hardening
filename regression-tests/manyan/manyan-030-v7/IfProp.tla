---- MODULE IfProp ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = <<1, 2>>[x + 1]
Spec == Init /\ [][Next]_x
Prop == IF x = 1 THEN <>(x = 5) ELSE FALSE
====
