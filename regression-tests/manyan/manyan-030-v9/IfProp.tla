---- MODULE IfProp ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == IF x = 0 THEN <>(x = 9) /\ [](x < 2 \/ <<1>>[x] = 1) ELSE FALSE
====
