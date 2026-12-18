---- MODULE StepProperty ----
EXTENDS Integers, Sequences
VARIABLES x, y
Init == x = 0 /\ y = 0
Next == x < 2 /\ x' = x + 1 /\ UNCHANGED y
Spec == Init /\ [][Next]_<<x, y>>
Prop == <>[][x >= 0]_(Head(<<>>))
====
