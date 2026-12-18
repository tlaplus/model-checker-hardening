---- MODULE LevelArg ----
VARIABLE x
Init == x \in BOOLEAN
Next == x' \in BOOLEAN
Spec == Init /\ [][Next]_x
Op(P(_)) == FALSE
L(p) == x
Prop == Op(LAMBDA p : x) ~> []<><<x' # x>>_x
====
