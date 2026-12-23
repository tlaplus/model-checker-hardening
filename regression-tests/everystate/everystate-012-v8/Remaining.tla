---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
L(p) == x
Op(P(_)) == LET Q(z) == P(z) IN FALSE
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == Op(L) ~> []<><<x' # x>>_x
====
