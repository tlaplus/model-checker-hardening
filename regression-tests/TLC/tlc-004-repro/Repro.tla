---- MODULE Repro ----
EXTENDS Integers

ASSUME (CHOOSE x \in {[t \in {"Tag"} |-> [y \in {} |-> 0]] : i \in -900000 .. 0} : TRUE)["Tag"]

====
