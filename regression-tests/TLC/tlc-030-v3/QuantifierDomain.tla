---- MODULE QuantifierDomain ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x' = x
Spec == Init /\ [][Next]_x
Prop == \A q \in {Head(<<>>), x} : q = 0
====
