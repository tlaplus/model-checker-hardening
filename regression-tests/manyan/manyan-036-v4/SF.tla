---- MODULE SF ----
EXTENDS Integers
Min(n) == IF n > 20 THEN 20 ELSE n
Fib(n) == LET fib[k \in 0..Min(n)] == IF k < 2 THEN k ELSE fib[k - 1] + fib[k - 2] IN fib[Min(n)]
VARIABLE step
Init == step = 0
Next == step < 5 /\ step' = step + 1
Spec == Init /\ [][Next]_step /\ SF_(Fib(Fib(step + 10)))(FALSE)
P == <>TRUE
====
