---- MODULE InfiniteProduct ----
EXTENDS Integers
VARIABLE x
Init == x = 0
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Inv == LET S == {1} \X Int IN <<1, 2>> \in S
====
