---- MODULE UnchangedLet ----
VARIABLE x
Init == x = 0
Next == (LET y == x IN y)' = x
Inv == TRUE
====
