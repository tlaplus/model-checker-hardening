---- MODULE Remaining ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
L(p) == x
Op(P(_)) == FALSE
Op2(P(_)) == Op(LAMBDA p : P(p))
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == Op2(L) ~> []<><<x' # x>>_x
====
