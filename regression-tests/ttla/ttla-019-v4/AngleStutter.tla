---- MODULE AngleStutter ----
VARIABLE b
Init == b \in {TRUE, FALSE}
Next == b' = ~b
Spec == Init /\ [][Next]_b
Prop == <>~<>(<<CASE b -> FALSE>>_b)
====
