---- MODULE DeferredVariant ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Mk(i, v) == [t \in {i} |-> v]
Init == x = Mk(1, VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>))[1]
Next == UNCHANGED x
====
