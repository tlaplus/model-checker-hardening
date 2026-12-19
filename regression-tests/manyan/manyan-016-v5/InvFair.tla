---- MODULE InvFair ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Next == x < 10 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == x < 2
Prop == <>(FALSE /\ [](Head(<<>>) = x))
====
