---- MODULE LazyFunctionChoose ----
VARIABLE x
Init == x = {[e \in SUBSET {1} |-> CHOOSE c \in {} : TRUE],
             [e \in SUBSET {1} |-> 1]}
Next == UNCHANGED x
====
