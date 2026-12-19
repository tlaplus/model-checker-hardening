---- MODULE EnabledConst ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Inv == ~ENABLED (<<x' = x + 1>>_FALSE)
====
