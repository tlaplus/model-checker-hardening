---- MODULE LevelArg ----
VARIABLE x
Init == x \in BOOLEAN
Next == x' \in BOOLEAN
Spec == Init /\ [][Next]_x
Op(P(_)) == FALSE
L(p) == x
OpX(P(_)) == x
Prop == OpX(L) ~> []<><<x' # x>>_x
====
