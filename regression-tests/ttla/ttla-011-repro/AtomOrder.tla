---- MODULE AtomOrder ----
EXTENDS Integers
VARIABLE x, y
Init == x = 0 /\ y = 0
Next == x < 3 /\ x' = x + 1 /\ y' = <<x>>
Spec == Init /\ [][Next]_<<x, y>>
Inv == x > 0
P == <<1, 2, 3>>[x] > 0
Prop == FALSE ~> (P ~> FALSE)
====
