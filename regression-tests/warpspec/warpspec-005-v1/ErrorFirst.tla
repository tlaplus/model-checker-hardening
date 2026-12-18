---- MODULE ErrorFirst ----
EXTENDS Integers
VARIABLE x
Init == x \in {TRUE, FALSE}
Next == UNCHANGED x
Inv == CASE x -> FALSE
====
