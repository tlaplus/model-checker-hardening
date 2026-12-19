---- MODULE SharedSet ----
EXTENDS Naturals
VARIABLES n, x
Init == n \in 1..2000 /\ x = {}
Next == \E p \in {{8, 7, 6, 5, 4, 3, 2, 1}} : x = {} /\ x' = p /\ UNCHANGED n
Inv == x \in {{}, 1..8}
====
