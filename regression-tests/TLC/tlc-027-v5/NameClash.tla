---- MODULE NameClash ----
EXTENDS Integers
VARIABLE step
L == INSTANCE Lib
Init == step = 0
Next == UNCHANGED step
Inv == L!Twice(1) = 3 /\ step = 0
====
