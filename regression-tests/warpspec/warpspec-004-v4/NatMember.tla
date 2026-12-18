---- MODULE NatMember ----
EXTENDS Naturals, Sequences
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == <<x>> \notin {Seq(Nat), {<<1>>}}
====
