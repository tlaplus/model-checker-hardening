---- MODULE InitError ----
EXTENDS Sequences
VARIABLE x
Init == x = Head(<<>>)
Next == UNCHANGED x
====
