---- MODULE NatMember ----
EXTENDS Naturals, Sequences
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == {} \in {Nat, {1}}
====
