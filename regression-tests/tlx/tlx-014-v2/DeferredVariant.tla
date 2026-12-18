---- MODULE DeferredVariant ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
LenOf(s) == LET r[t \in {s}] == Len(t) IN r[s]
LenAt(s) == LET r[t \in {1}] == Len(s) IN r[1]
Init == x = LenAt(VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>))
Next == UNCHANGED x
====
