---- MODULE GuardDisjunct ----
EXTENDS Integers, Sequences
VARIABLE x
Init == x = 0
Sorted(s) == Len(s) <= 1 \/ (s[1] <= s[2] /\ Sorted(Tail(s)))
Next == Sorted(<<1>>) /\ x = 7 /\ x' = x + 1
====
