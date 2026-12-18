---- MODULE UnionString ----

VARIABLE value

Init == value = UNION {STRING}
Next == UNCHANGED value
Inv == TRUE

====
