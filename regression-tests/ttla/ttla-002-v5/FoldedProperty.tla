---- MODULE FoldedProperty ----
EXTENDS Integers
VARIABLE x
Init == x = FALSE
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == IF (CHOOSE b \in BOOLEAN : FALSE) THEN FALSE ELSE x
Inv == x
====
