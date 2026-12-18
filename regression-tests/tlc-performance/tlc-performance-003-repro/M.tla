---- MODULE M ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == (x < 5 /\ x' = x + 1) \/ UNCHANGED x
Spec == Init /\ [][Next]_x
P == x >= 0
G == []P \/ (P /\ <>~P)
NotG == <>~P /\ (~P \/ []P)
R == []G \/ [][]G \/ (G /\ <>NotG)
Prop == <>R
====
