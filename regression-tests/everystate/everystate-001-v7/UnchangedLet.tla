---- MODULE UnchangedLet ----
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Inv == ENABLED ((LET y == x IN y)' = x)
====
