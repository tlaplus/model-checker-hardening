---- MODULE AngleStutter ----
VARIABLE b
Init == b \in {TRUE, FALSE}
Next == b' = FALSE
Spec == Init /\ [][Next]_b
Prop == <>~<>(<<CASE b -> FALSE>>_<<b>>)
====
