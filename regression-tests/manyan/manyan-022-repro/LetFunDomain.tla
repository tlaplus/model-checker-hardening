---- MODULE LetFunDomain ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
Init == x = LET r[t \in {VariantGetOrElse("A", Variant("B", CASE FALSE -> <<1>>), <<1, 2, 3>>)}] == Len(t)
            IN r[<<1, 2, 3>>]
Next == UNCHANGED x
====
