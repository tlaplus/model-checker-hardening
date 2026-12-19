---- MODULE NestedLeadsTo ----
EXTENDS Naturals
VARIABLE x
Init == x = 0
Next == x < 3 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == ((((((((x = 1) ~> (x = 2)) ~> FALSE) ~> FALSE) ~> FALSE) ~> FALSE)
          ~> FALSE) ~> FALSE) ~> FALSE
====
