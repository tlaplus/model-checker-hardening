---- MODULE CaseConjunct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = <<1>>[x + 5]
Inv == TRUE
====
