---- MODULE DeferredVariant ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Init == x = VariantGetUnsafe("A", Variant("A", VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)))
Next == UNCHANGED x
====
