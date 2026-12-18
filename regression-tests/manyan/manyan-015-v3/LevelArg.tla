---- MODULE LevelArg ----
VARIABLE x
Init == x \in BOOLEAN
Next == x' \in BOOLEAN
Spec == Init /\ [][Next]_x
Op(P(_)) == FALSE
L(p) == x
Prop == (LET L2(p) == x IN Op(L2)) ~> [][x' = x]_x
====
