---- MODULE TupleRecord ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Inv == {<<1>>, <<1, 2>>, [A |-> 1]} # {}
====
