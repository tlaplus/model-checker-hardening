---- MODULE AngleStutter ----
VARIABLE b
Init == b \in {TRUE, FALSE}
Next == b' = FALSE
Spec == Init /\ [][Next]_b
Prop == []<>(<<b' # b /\ CASE b -> FALSE>>_b)
====
