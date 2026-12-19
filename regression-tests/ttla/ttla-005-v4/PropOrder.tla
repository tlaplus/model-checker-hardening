---- MODULE PropOrder ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {0, 10}
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == TRUE
P == <<1>>[x] = 1
Prop == <>(P ~> FALSE)
====
