---- MODULE LetFunDomain ----
EXTENDS Integers, Sequences, Variants
VARIABLE x
F(n) == LET f[k \in 0..n] == k IN f[n]
Init == x = F(IF 2 \in DOMAIN [u \in {1} |-> CASE FALSE -> 1] THEN 0 ELSE 1)
Next == UNCHANGED x
====
