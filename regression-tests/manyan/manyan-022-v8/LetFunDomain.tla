---- MODULE LetFunDomain ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
LenAt(s) == LET r[t \in {1}] == Len(s) IN r[1]
Init == x = LenAt(VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>))
Next == UNCHANGED x
====
