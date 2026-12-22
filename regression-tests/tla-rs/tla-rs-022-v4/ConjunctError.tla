---- MODULE ConjunctError ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == <>(<<1>>[x + 1] = 7) /\ []<>(x = 5)
====
