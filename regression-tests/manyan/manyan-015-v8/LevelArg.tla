---- MODULE LevelArg ----
VARIABLE x
Init == x \in BOOLEAN
Next == x' \in BOOLEAN
Spec == Init /\ [][Next]_x
Op(P(_)) == FALSE
L(p) == x
LC(p) == p
Prop == Op(LC) ~> []<><<x' # x>>_x
====
