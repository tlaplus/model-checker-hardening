---- MODULE SF ----
EXTENDS Integers
L == INSTANCE Lib
VARIABLE step
Init == step = 0
Next == step < 5 /\ step' = step + 1
Spec == Init /\ [][Next]_step /\ SF_(L!Fib(L!Fib(step + 10)))(FALSE)
P == <>TRUE
====
