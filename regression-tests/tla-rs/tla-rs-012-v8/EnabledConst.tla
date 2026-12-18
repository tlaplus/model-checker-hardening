---- MODULE EnabledConst ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1 /\ ~(<<TRUE>>_FALSE)
Inv == ENABLED (~(<<TRUE>>_FALSE))
====
