---- MODULE ConstantFalseTableau ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == IF FALSE THEN <>(x = 1) ELSE 1 = 2
====
