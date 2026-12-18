---- MODULE TraceRecovery ----
EXTENDS Integers
VARIABLES x, n
Init == x = <<1>> /\ n = 0
Next == /\ n < 2
        /\ n' = n + 1
        /\ x' = IF n = 1 THEN [i \in Int |-> i] ELSE <<2>>
====
