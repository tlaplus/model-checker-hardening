---- MODULE FoldedProperty ----
EXTENDS Integers, Variants
VARIABLE x
Init == x \in BOOLEAN
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == VariantGetOrElse("A", Variant("A", FALSE), x)
====
