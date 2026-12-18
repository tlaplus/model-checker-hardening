---- MODULE ReproVariant ----
EXTENDS Integers, Variants

ASSUME (CHOOSE x \in {Variant("Tag", [y \in {} |-> 0]) : i \in -900000 .. 0} : TRUE)["Tag"]

====
