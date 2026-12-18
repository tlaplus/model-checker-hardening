---- MODULE UnchangedLet ----
VARIABLE x
Init == x = 0
Next == UNCHANGED (LET y == 1 IN x)
Inv == TRUE
====
