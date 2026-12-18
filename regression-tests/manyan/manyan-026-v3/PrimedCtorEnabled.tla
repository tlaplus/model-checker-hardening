---- MODULE PrimedCtorEnabled ----
EXTENDS Integers, Variants
VARIABLE x
Init == x = TRUE
Next == x' = ~x
Inv == ENABLED (VariantGetUnsafe("T", Variant("T", x)'))
====
