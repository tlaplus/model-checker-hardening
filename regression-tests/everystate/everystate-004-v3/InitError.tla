---- MODULE InitError ----
VARIABLE x
Init == x = CASE FALSE -> 1
Next == UNCHANGED x
====
