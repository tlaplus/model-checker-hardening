---- MODULE LazyConstructor ----
EXTENDS Integers, Sequences, Variants
VARIABLE f
Init == f = [i \in {"1"} |-> FALSE]
Next == UNCHANGED f
Inv == VariantTag(<<Variant("T", f["ZH"]), "">>[1]) = "T"
====
