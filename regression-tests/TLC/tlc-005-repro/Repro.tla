---- MODULE Repro ----
EXTENDS Integers, Sequences

VARIABLE step

Init == step = 0
Next ==
  \/ (Head(<<>>) = 0 /\ step' = step + 1)
  \/ \E i \in 1 .. 411248002 : step' = step
Inv == TRUE
Bound == step <= 5
====
