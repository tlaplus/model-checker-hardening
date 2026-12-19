---- MODULE VariantSegv ----
EXTENDS Integers, Variants
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == (IF VariantFilter("A", {Variant("A", x), 1})[1] THEN TRUE ELSE TRUE) ~> FALSE
====
