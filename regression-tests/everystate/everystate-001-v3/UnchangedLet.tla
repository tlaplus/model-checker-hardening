---- MODULE UnchangedLet ----
VARIABLE x
Init == x = 0
Next == UNCHANGED <<LET y == x IN y>>
Inv == TRUE
====
