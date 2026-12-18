---- MODULE InitError ----
EXTENDS Sequences
VARIABLE x
Init == x = 0
Next == x' = Head(<<>>)
====
