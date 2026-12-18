---- MODULE NextLazy ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = Head(<<>>)
Spec == Init /\ [][Next]_x
====
