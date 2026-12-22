---- MODULE FairSubscript ----
EXTENDS Integers, Sequences
VARIABLE x
Bad == Head(<<>>)
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 2
Prop == WF_Bad(FALSE)
====
