---- MODULE EmptyCodomain ----
VARIABLE fs
Init == fs = [{1} -> {}]
Next == UNCHANGED fs
\* Both sides are the empty set, so the invariant holds in every state.
Inv == fs = [{2} -> {}]
====
