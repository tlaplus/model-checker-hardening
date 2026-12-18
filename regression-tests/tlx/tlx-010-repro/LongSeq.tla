---- MODULE LongSeq ----
EXTENDS Integers, Sequences
VARIABLES s, n
Init == s = <<0>> /\ n = 0
Next == n < 14 /\ n' = n + 1
          /\ (s' = s \o s \/ s' = Append(s, n) \/ s' = SubSeq(s, 1, Len(s) \div 2))
====
