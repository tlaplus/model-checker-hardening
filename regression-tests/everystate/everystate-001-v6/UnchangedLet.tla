---- MODULE UnchangedLet ----
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == LET y == x IN ENABLED UNCHANGED y
====
