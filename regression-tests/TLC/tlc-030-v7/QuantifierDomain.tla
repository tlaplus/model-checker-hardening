---- MODULE QuantifierDomain ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x \in {}
Next == x' = x
Spec == Init /\ [][Next]_x
Prop == \A q \in {<<1>>[2]} : q = 0
====
