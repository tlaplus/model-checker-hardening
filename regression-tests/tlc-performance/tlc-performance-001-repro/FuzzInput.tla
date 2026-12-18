---- MODULE FuzzInput ----
EXTENDS Integers, Sequences
RECURSIVE Fold(_, _, _)
Fold(Op(_, _), acc, seq) ==
    IF seq = <<>> THEN acc
    ELSE Fold(Op, Op(acc, Head(seq)), Tail(seq))
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Keep(a, b) == [field2 |-> a]["field2"]
Inv == Fold(Keep, [field1 |-> x], [i \in 1..220 |-> ""]).field1 >= x
Spec == Init /\ [][Next]_x
====
