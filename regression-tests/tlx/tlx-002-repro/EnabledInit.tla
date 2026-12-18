---- MODULE EnabledInit ----
VARIABLE x
Init == x = ENABLED FALSE
Next == UNCHANGED x
Inv == x = FALSE
====
