---- MODULE StepProperty ----
EXTENDS Integers
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Spec == Init /\ [][Next]_<<x, y>>
Prop == [][<<1, 2>>[x + 3] = 1]_<<x, y>>
====
