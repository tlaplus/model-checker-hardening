---- MODULE FoldedProperty ----
EXTENDS Integers
VARIABLE x
Init == x \in BOOLEAN
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == FALSE /\ x
====
