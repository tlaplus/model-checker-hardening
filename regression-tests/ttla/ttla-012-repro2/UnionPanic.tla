---- MODULE UnionPanic ----
EXTENDS Integers
R == INSTANCE RecursionTLC
VARIABLE x
Init == x = 0
Next == \E a \in {R!SetUnionAll({Nat, {1}})} : x' = x + 1
Spec == Init /\ [][Next]_x /\ WF_FALSE(<<{1}, {2}>>[x] = {})
Prop == <>TRUE
====
