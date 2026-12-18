---- MODULE FoldedProperty ----
EXTENDS Integers
VARIABLE x
Init == x \in BOOLEAN
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == IF 1 = 1 THEN FALSE ELSE x
====
