---- MODULE SF ----
EXTENDS Integers
L == INSTANCE Lib
VARIABLE step
Init == step = 0
Next == step < 5 /\ step' = step + 1
Spec == Init /\ [][Next]_step /\ SF_step(L!Fib(L!Fib(step + 10)) = 0)
P == <>TRUE
====
