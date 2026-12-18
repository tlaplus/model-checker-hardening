---- MODULE LevelArg ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Op(P(_)) == FALSE
L(p) == x
LC(p) == 1
Prop == Op(L) ~> []<><<x' # x>>_x
====
