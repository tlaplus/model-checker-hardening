---- MODULE VariantDomain ----
EXTENDS Integers, Sequences, Variants
VARIABLE x

Init == x = LET r[t \in {Len(VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>))}] == t IN r[3]
Next == UNCHANGED x
====
