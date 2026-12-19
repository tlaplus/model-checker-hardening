---- MODULE ConstantOperand ----
EXTENDS Integers
VARIABLE x
Init == x \in {}
Next == x < 2 /\ x' = x + 1
Spec == Init /\ [][Next]_x
Prop == ((1 \div 0 = 1) <=> (x = 0)) ~> FALSE
====
