---- MODULE QuantifierDomain ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = x
Spec == Init /\ [][Next]_x
Prop == \A q \in Head(<<>>) : q = 0
Inv == x = 1
====
