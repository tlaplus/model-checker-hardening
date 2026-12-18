---- MODULE VariantDomain ----
EXTENDS Integers, Sequences, Variants
VARIABLE x

Init == x = Len(VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>))
Next == UNCHANGED x
====
