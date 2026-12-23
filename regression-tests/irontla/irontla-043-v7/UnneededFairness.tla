---- MODULE UnneededFairness ----
EXTENDS Integers, Sequences, FiniteSets
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == []<><<CASE x = 1 -> FALSE>>_x
====
