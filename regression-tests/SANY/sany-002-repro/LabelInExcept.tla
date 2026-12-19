---- MODULE LabelInExcept ----

VARIABLE x

Init == x = [[a |-> 0] EXCEPT !["a"] = (inside :: 1)]
Next == UNCHANGED x

====
