---- MODULE EnabledPrime ----
VARIABLES b, c
Init == b = FALSE /\ c = FALSE
Next == b = FALSE /\ b' = TRUE /\ c' = (ENABLED (b = TRUE))'
Inv == c = FALSE
====
