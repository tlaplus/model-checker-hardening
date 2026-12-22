---- MODULE NextErrorProperty ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x' = <<1, 2>>[x]
Spec == Init /\ [][Next]_x
Prop == SF_x(x' = 1)
====
