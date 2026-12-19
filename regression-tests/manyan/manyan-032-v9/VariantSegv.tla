---- MODULE VariantSegv ----
EXTENDS Integers, Variants
VARIABLE x
Init == x = 0
Next == UNCHANGED x
Spec == Init /\ [][Next]_x
Prop == <>(IF {e \in {[A |-> x], 1} : TRUE} = {} THEN TRUE ELSE TRUE)
====
