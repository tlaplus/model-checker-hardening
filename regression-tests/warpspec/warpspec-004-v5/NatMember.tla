---- MODULE NatMember ----
EXTENDS Naturals, Sequences
VARIABLE x
Init == x = CHOOSE s \in {Nat, {}} : FALSE
Next == UNCHANGED x
Inv == TRUE
====
