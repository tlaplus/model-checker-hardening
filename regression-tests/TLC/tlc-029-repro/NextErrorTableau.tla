---- MODULE NextErrorTableau ----
EXTENDS Integers
VARIABLES x, b
Init == x = 0 /\ b = FALSE
Next == x' = (CHOOSE k \in {1} : FALSE) /\ b' = b
Spec == Init /\ [][Next]_<<x, b>>
Prop == [](((b ~> FALSE) ~> b) ~> FALSE)
====
