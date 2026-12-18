---- MODULE RecursiveDisjunct ----
EXTENDS Integers, Sequences
VARIABLES x, y
RECURSIVE Sorted(_)
Sorted(s) == Len(s) <= 1 \/ (s[1] <= s[2] /\ Sorted(Tail(s)))
Init == x = 0 /\ y = 0
NotRec(s) == Len(s)
<= 1 \/ s[1] <= s[2]
Next == x < 2 /\ NotRec(<<1>>) /\ x' = x + 1 /\ y' = y
Inv == TRUE
====
