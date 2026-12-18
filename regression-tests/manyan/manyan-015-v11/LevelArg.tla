---- MODULE LevelArg ----
VARIABLE x
Init == x \in BOOLEAN
Next == x' \in BOOLEAN
Spec == Init /\ [][Next]_x
Op(P(_)) == FALSE
L(p) == x
OpU(P(_)) == P(1) /\ FALSE
Prop == OpU(L) ~> []<><<x' # x>>_x
====
