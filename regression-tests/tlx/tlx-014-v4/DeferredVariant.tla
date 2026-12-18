---- MODULE DeferredVariant ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]
Len2(s) == Len(s)
Init == x = Len2(VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>))
Next == UNCHANGED x
====
