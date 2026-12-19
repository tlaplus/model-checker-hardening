---- MODULE PrefixOverflow ----
EXTENDS Naturals, Sequences
RECURSIVE Double(_)
Double(s) == IF s = <<>> THEN <<>> ELSE <<2 * Head(s)>> \o Double(Tail(s))
VARIABLES x, n
Init == x = <<1>> /\ n = 0
Next == \/ n < 5 /\ x' = Double(x) \o <<1, 2, 3>> \o x \o <<1, 2, 3>> /\ n' = n + 1
        \/ UNCHANGED <<x, n>>
Spec == Init /\ [][Next]_<<x, n>>
Live == <>FALSE
====
