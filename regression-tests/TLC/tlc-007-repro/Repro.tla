---- MODULE Repro ----
EXTENDS Integers, Sequences

VARIABLES x, step

Init == x = TRUE /\ step = 0
Next ==
  \/ x' = FALSE /\ step' = step + 1
  \/ x' \in {Head(<<>>)} /\ step' = step + 1
Inv == IF x THEN TRUE ELSE CHOOSE b \in {} : TRUE
Bound == step <= 4
====
